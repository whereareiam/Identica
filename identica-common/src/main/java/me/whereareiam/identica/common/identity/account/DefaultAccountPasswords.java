package me.whereareiam.identica.common.identity.account;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.identity.account.AccountPasswords;
import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.provider.password.ProviderPasswords;
import me.whereareiam.identica.type.provider.ProviderState;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Finds an account's password at the enabled providers the account is linked to.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class DefaultAccountPasswords implements AccountPasswords {
	private final ProviderManager providerManager;
	private final ProviderLinkPersistenceService providerLinkPersistenceService;

	@Override
	public boolean exists(@NotNull UUID accountUniqueId) {
		return find(accountUniqueId).isPresent();
	}

	@Override
	public @NotNull PasswordResetResult reset(@NotNull UUID accountUniqueId, @NotNull String password) {
		return find(accountUniqueId)
				.map(found -> found.passwords().reset(found.providerSubject(), password))
				.orElseGet(PasswordResetResult::noPassword);
	}

	private @NotNull Optional<AccountPassword> find(@NotNull UUID accountUniqueId) {
		return providerLinkPersistenceService.findByUniqueId(accountUniqueId).stream()
				.flatMap(link -> passwords(link.getProviderId()).map(passwords -> new AccountPassword(passwords, link)))
				.filter(found -> found.passwords().exists(found.providerSubject()))
				.findFirst();
	}

	private @NotNull Stream<ProviderPasswords> passwords(@NotNull String providerId) {
		return providerManager.getProviders().stream()
				.filter(provider -> provider.getState() == ProviderState.ENABLED && isProvider(provider, providerId))
				.flatMap(provider -> provider.getPasswords().stream());
	}

	private static boolean isProvider(@NotNull InternalProvider provider, @NotNull String providerId) {
		return provider.getDescriptor() != null && providerId.equalsIgnoreCase(provider.getDescriptor().getId());
	}

	private record AccountPassword(ProviderPasswords passwords, AccountProviderLink link) {
		private String providerSubject() {
			return link.getProviderSubject();
		}
	}
}
