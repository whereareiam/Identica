package me.whereareiam.identica.provider.password;

import me.whereareiam.identica.model.identity.PasswordResetResult;
import org.jetbrains.annotations.NotNull;

/**
 * The passwords of a provider whose players log in with one. The provider binds it, and Identica replaces an
 * account's password through it without knowing how the provider checks or stores passwords:
 *
 * <pre>{@code
 * Multibinder.newSetBinder(binder(), ProviderPasswords.class).addBinding().to(ExamplePasswords.class);
 * }</pre>
 *
 * <p>Addons do not call it: they use {@link me.whereareiam.identica.identity.account.AccountPasswords}.</p>
 */
public interface ProviderPasswords {
	/**
	 * Tells whether a player has a password at this provider.
	 *
	 * @param providerSubject the player's subject at the provider
	 * @return whether there is a password to replace
	 */
	boolean exists(@NotNull String providerSubject);

	/**
	 * Replaces a player's password without asking for the old one, after checking the provider's password rules.
	 *
	 * @param providerSubject the player's subject at the provider
	 * @param password the new password
	 * @return the outcome
	 */
	@NotNull PasswordResetResult reset(@NotNull String providerSubject, @NotNull String password);
}
