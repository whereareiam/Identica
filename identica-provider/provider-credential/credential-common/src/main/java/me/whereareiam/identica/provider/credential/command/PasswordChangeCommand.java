package me.whereareiam.identica.provider.credential.command;

import com.google.inject.Inject;
import com.google.inject.Provider;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.provider.credential.CredentialConstants;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.config.CredentialSettings;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.cryptography.PasswordCandidate;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.type.PasswordChangeReason;
import me.whereareiam.identica.provider.credential.util.PasswordRules;
import me.whereareiam.identica.util.UniqueIdGenerator;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class PasswordChangeCommand {
	private final CredentialMessages messages;
	private final Provider<CredentialSettings> settingsProvider;
	private final SessionService sessionService;
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;
	private final PasswordRules passwordPolicy;

	@Definition("change-password")
	@Command("changepassword <current> <new> [repeat]")
	public void changePassword(
			@NotNull Actor sender,
			@Argument(value = "current", parserName = "password") String current,
			@Argument(value = "new", parserName = "password") String next,
			@Argument(value = "repeat", parserName = "password") @Nullable String repeat
	) {
		if (!(sender instanceof Identity identity))
			return;

		Session session = sessionService.findByConnection(identity.getAccountUniqueId(), SessionConnection.of(identity.getUniqueId())).join().orElse(null);
		if (session == null) {
			identity.send(messages.passwordChange().notLoggedIn());
			return;
		}

		if (next == null || isRepeatMismatch(next, repeat)) {
			identity.send(messages.passwordChange().mismatch());
			return;
		}

		Message violation = passwordPolicy.check(next);
		if (violation != null) {
			identity.send(violation);
			return;
		}

		String providerSubject = null;
		if (session.getProviderId() != null
				&& session.getProviderId().equalsIgnoreCase(CredentialConstants.PROVIDER_ID)) {
			providerSubject = session.getProviderSubject();
		}
		if (providerSubject == null || providerSubject.isBlank())
			providerSubject = resolveProviderSubject(identity.getConnectionUsername());
		CredentialAccount credential = providerSubject != null
				? credentialService.find(providerSubject).orElse(null)
				: null;
		if (credential == null) {
			identity.send(messages.login().notRegistered());
			return;
		}

		if (!cryptographyService.verify(credential, current)) {
			identity.send(messages.passwordChange().invalidCurrent());
			return;
		}

		PasswordCandidate candidate = cryptographyService.hash(next);
		if (candidate != null) {
			credentialService.updatePassword(
					credential,
					candidate.getPasswordHash(),
					candidate.getHashingMethod(),
					PasswordChangeReason.CHANGE
			);
		}
		identity.send(messages.passwordChange().changed());
	}

	private boolean isRepeatMismatch(@NotNull String next, String repeat) {
		if (repeat != null && !repeat.isBlank())
			return !next.equals(repeat);

		return requiresRepeat();
	}

	private boolean requiresRepeat() {
		CredentialSettings settings = settingsProvider.get();
		if (settings == null || settings.getScenario() == null)
			return true;

		CredentialSettings.Scenario.ChangePassword changePassword = settings.getScenario().getChangePassword();
		return changePassword == null || changePassword.isRequireRepeat();
	}

	private String resolveProviderSubject(String username) {
		if (username == null) return null;
		UUID uuid = UniqueIdGenerator.offlinePlayerUniqueId(username);
		return uuid != null ? uuid.toString() : null;
	}
}
