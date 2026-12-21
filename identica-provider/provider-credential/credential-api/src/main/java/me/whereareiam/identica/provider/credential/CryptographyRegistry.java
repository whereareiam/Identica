package me.whereareiam.identica.provider.credential;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * The password checks Credential knows, by id. Ids are compared without regard to case.
 */
public interface CryptographyRegistry {
	/**
	 * Finds the check an account's hashing method names.
	 *
	 * @param id the hashing method
	 * @return the check, or {@code null} when none has that id
	 */
	@Nullable PasswordCheck check(@Nullable String id);

	/**
	 * Finds the algorithm that can hash new passwords under an id.
	 *
	 * @param id the algorithm's id
	 * @return the algorithm, or {@code null} when none has that id or the check with it only checks
	 */
	@Nullable CryptographyAlgorithm algorithm(@Nullable String id);

	/**
	 * Returns every registered check, algorithms included.
	 *
	 * @return the checks, in no particular order
	 */
	@NotNull Collection<PasswordCheck> all();

	/**
	 * Registers a check. The first check registered under an id keeps it.
	 *
	 * @param check the check
	 * @return {@code true} when it was registered; {@code false} when its id is blank or taken
	 */
	boolean register(@NotNull PasswordCheck check);

	/**
	 * Removes the check with an id.
	 *
	 * @param id the id
	 * @return {@code true} when a check was removed
	 */
	boolean unregister(@NotNull String id);
}
