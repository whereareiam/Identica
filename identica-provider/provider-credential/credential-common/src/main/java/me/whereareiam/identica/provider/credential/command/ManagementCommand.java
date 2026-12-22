package me.whereareiam.identica.provider.credential.command;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.identity.provider.AccountProviderProfile;
import me.whereareiam.identica.model.identity.username.UsernameWriteResult;
import me.whereareiam.identica.persistence.AccountReservationPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderProfilePersistenceService;
import me.whereareiam.identica.provider.credential.CredentialConstants;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.account.CredentialPasswords;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.cryptography.PasswordCandidate;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.resolver.CredentialSubjectResolver;
import me.whereareiam.identica.provider.credential.type.PasswordChangeReason;
import me.whereareiam.identica.provider.credential.util.PasswordRules;
import me.whereareiam.identica.type.identity.AccountUsernameSource;
import me.whereareiam.identica.util.UniqueIdGenerator;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ManagementCommand {
	private final CredentialMessages messages;
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;
	private final PasswordRules passwordPolicy;
	private final CredentialPasswords passwords;
	private final AccountService accountService;
	private final ProviderLinkPersistenceService providerLinkPersistenceService;
	private final ProviderProfilePersistenceService providerProfilePersistenceService;
	private final AccountReservationPersistenceService accountReservationPersistenceService;
	private final UniqueIdGenerator uniqueIdGenerator;
	private final CredentialSubjectResolver subjectResolver;

	/**
	 * Registers a Credential account for a player who has not joined yet. Only a new account is registered: a
	 * username an account holds in any case, through any provider, is refused and the account is named.
	 */
	@Definition("admin-force-register")
	@Command("identica credential register <username> <password>")
	public void forceRegister(
			@NotNull Actor sender,
			@Argument("username") String username,
			@Argument(value = "password", parserName = "password") String password
	) {
		String providerSubject = offlineSubject(username);
		if (providerSubject == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		Account existing = findExistingAccount(username, providerSubject);
		if (existing != null) {
			sender.send(messages.admin().accountExists(username, existing.getUsername(), existing.getUniqueId().toString()));
			return;
		}

		if (credentialService.find(providerSubject).isPresent()) {
			sender.send(messages.admin().alreadyRegistered());
			return;
		}

		Message violation = passwordPolicy.check(password);
		if (violation != null) {
			sender.send(violation);
			return;
		}

		PasswordCandidate candidate = cryptographyService.hash(password);
		if (candidate == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		Account account = createAccount(sender, username, providerSubject);
		if (account == null) return;

		linkCredential(account, username, providerSubject);
		CredentialAccount credential = credentialService.register(
				providerSubject,
				candidate.getPasswordHash(),
				candidate.getHashingMethod(),
				PasswordChangeReason.ADMIN_SET
		).orElse(null);
		if (credential == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		sender.send(messages.admin().registered());
	}

	@Definition("admin-set-password")
	@Command("identica credential setpassword <username> <password>")
	public void setPassword(
			@NotNull Actor sender,
			@Argument("username") String username,
			@Argument(value = "password", parserName = "password") String password
	) {
		String providerSubject = subjectResolver.resolve(username);
		if (providerSubject == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		CredentialAccount credential = credentialService.find(providerSubject).orElse(null);
		if (credential == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		PasswordResetResult result = passwords.replace(credential, password, PasswordChangeReason.ADMIN_SET);
		if (result.getMessage() != null) {
			sender.send(result.getMessage());
			return;
		}
		if (result.getStatus() != PasswordResetResult.Status.CHANGED) {
			sender.send(messages.admin().notFound());
			return;
		}

		sender.send(messages.admin().passwordSet());
	}

	/**
	 * Returns the account the username or its Credential subject belongs to already: the account linked to the
	 * subject, or else an account holding the username in any case, whichever provider it uses.
	 */
	private @Nullable Account findExistingAccount(@NotNull String username, @NotNull String providerSubject) {
		Account linked = providerLinkPersistenceService.findBySubject(CredentialConstants.PROVIDER_ID, providerSubject)
				.flatMap(link -> accountService.find(link.getUniqueId()))
				.orElse(null);
		if (linked != null) return linked;

		return accountService.find(username).stream().findFirst().orElse(null);
	}

	/**
	 * Creates the account a registering player would get. It takes the UUID reserved for its username, as a
	 * registering player's account does, or else the one {@code uniqueIdMode} assigns; {@code PREMIUM} always
	 * assigns its own. A refusal is told to the sender, and nothing is created.
	 */
	private @Nullable Account createAccount(@NotNull Actor sender, @NotNull String username, @NotNull String providerSubject) {
		UUID uniqueId = resolveNewAccountId(username, providerSubject);
		if (uniqueId == null) {
			sender.send(messages.admin().notFound());
			return null;
		}

		Account holder = accountService.find(uniqueId).orElse(null);
		if (holder != null) {
			sender.send(messages.admin().reservationTaken(username, holder.getUsername(), holder.getUniqueId().toString()));
			return null;
		}

		long now = System.currentTimeMillis();
		Account account = Account.builder()
				.uniqueId(uniqueId)
				.username(username)
				.createdAt(now)
				.lastSeenAt(now)
				.build();
		UsernameWriteResult result = accountService.create(account, AccountUsernameSource.PROVIDER, CredentialConstants.PROVIDER_ID);
		if (!result.isWritten()) {
			refuseTakenUsername(sender, username, result.getHolderUniqueId());
			return null;
		}

		deleteReservation(username);

		return account;
	}

	/**
	 * Names the account that took the username between the check and the creation.
	 */
	private void refuseTakenUsername(@NotNull Actor sender, @NotNull String username, @Nullable UUID holderUniqueId) {
		Account holder = holderUniqueId != null ? accountService.find(holderUniqueId).orElse(null) : null;
		if (holder == null) {
			sender.send(messages.admin().notFound());
			return;
		}

		sender.send(messages.admin().accountExists(username, holder.getUsername(), holder.getUniqueId().toString()));
	}

	/**
	 * Gives a new account its Credential link and provider profile. Without them the player would join as
	 * unregistered despite the password.
	 */
	private void linkCredential(@NotNull Account account, @NotNull String username, @NotNull String providerSubject) {
		long now = System.currentTimeMillis();
		providerLinkPersistenceService.upsert(AccountProviderLink.builder()
				.uniqueId(account.getUniqueId())
				.providerId(CredentialConstants.PROVIDER_ID)
				.providerSubject(providerSubject)
				.primaryLink(true)
				.linkedAt(now)
				.lastSeenAt(now)
				.build());
		providerProfilePersistenceService.upsert(AccountProviderProfile.builder()
				.providerId(CredentialConstants.PROVIDER_ID)
				.providerSubject(providerSubject)
				.providerUsername(username)
				.build());
	}

	private @Nullable UUID resolveNewAccountId(@NotNull String username, @NotNull String providerSubject) {
		UUID reserved = uniqueIdGenerator.requiresConfiguredUniqueId() ? null : findReservedId(username);
		if (reserved != null) return reserved;

		return uniqueIdGenerator.resolveConfiguredUniqueId(username, providerSubject, null);
	}

	private @Nullable UUID findReservedId(@NotNull String username) {
		String reservationKey = AccountReservationPersistenceService.usernameKey(username);
		if (reservationKey == null) return null;

		return accountReservationPersistenceService.find(reservationKey).orElse(null);
	}

	private void deleteReservation(@NotNull String username) {
		String reservationKey = AccountReservationPersistenceService.usernameKey(username);
		if (reservationKey == null) return;

		accountReservationPersistenceService.delete(reservationKey);
	}

	private static @Nullable String offlineSubject(@Nullable String username) {
		if (username == null) return null;

		UUID uuid = UniqueIdGenerator.offlinePlayerUniqueId(username);
		return uuid != null ? uuid.toString() : null;
	}
}
