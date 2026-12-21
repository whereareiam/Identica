package me.whereareiam.identica.provider.credential;

import org.jetbrains.annotations.NotNull;

/**
 * A way of checking a password against a stored hash.
 *
 * <p>Every account stores its hash together with the {@link #id()} of the check that reads it, so an
 * account keeps logging in after the configured algorithm changes. A check that can also make new
 * hashes is a {@link CryptographyAlgorithm}; a check that is only a check reads hashes another
 * plugin made, and Credential re-hashes such a password with the configured algorithm once it
 * verifies, when {@code cryptography.autoupgrade} is on.
 *
 * <p>Checks are registered in the {@link CryptographyRegistry}, usually by a Guice module that adds a
 * binding to the {@code PasswordCheck} set:
 * <pre>{@code
 * Multibinder.newSetBinder(binder(), PasswordCheck.class)
 *         .addBinding()
 *         .to(ExampleCheck.class);
 * }</pre>
 */
public interface PasswordCheck {
	/**
	 * Returns the id accounts store as their hashing method. Ids are compared without regard to case
	 * and never change once accounts use them.
	 *
	 * @return the id, such as {@code bcrypt}
	 */
	@NotNull String id();

	/**
	 * Checks a password against a hash this check reads.
	 *
	 * @param password the password the player typed
	 * @param hash the stored hash
	 * @return {@code true} when the password matches; {@code false} when it does not or the hash is
	 *         not in a form this check reads
	 */
	boolean verify(@NotNull String password, @NotNull String hash);
}
