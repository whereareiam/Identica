package me.whereareiam.identica.identity.account;

import me.whereareiam.identica.model.identity.PasswordResetResult;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * The passwords of Identica's accounts, whichever provider keeps them. An addon that lets players recover an account
 * replaces the password here once it is sure who is asking: Identica does not ask for the old password.
 *
 * <pre>{@code
 * AccountPasswords passwords = identica.findService(AccountPasswords.class).orElseThrow();
 * PasswordResetResult result = passwords.reset(accountUniqueId, typedPassword);
 * if (result.getStatus() == PasswordResetResult.Status.REFUSED)
 *     identity.send(result.getMessage());
 * }</pre>
 */
public interface AccountPasswords {
	/**
	 * Tells whether an account has a password at a provider that is enabled.
	 *
	 * @param accountUniqueId account id
	 * @return whether there is a password to replace
	 */
	boolean exists(@NotNull UUID accountUniqueId);

	/**
	 * Replaces an account's password after checking the provider's password rules. The account stays logged in where
	 * it is.
	 *
	 * @param accountUniqueId account id
	 * @param password the new password
	 * @return the outcome
	 */
	@NotNull PasswordResetResult reset(@NotNull UUID accountUniqueId, @NotNull String password);
}
