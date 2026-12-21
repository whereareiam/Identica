package me.whereareiam.identica.provider.credential;

import me.whereareiam.identica.provider.credential.model.CryptographyOptions;
import org.jetbrains.annotations.NotNull;

/**
 * A {@link PasswordCheck} that also makes new hashes. Only an algorithm can be configured as
 * {@code cryptography.algorithm}, the one new and upgraded passwords are hashed with.
 */
public interface CryptographyAlgorithm extends PasswordCheck {
	/**
	 * Hashes a password with a fresh salt.
	 *
	 * @param password the password to hash
	 * @param options the configured cost settings
	 * @return the hash, in the form {@link #verify(String, String)} reads
	 * @throws IllegalArgumentException when the options this algorithm needs are not positive
	 */
	@NotNull String hash(@NotNull String password, @NotNull CryptographyOptions options);
}
