package me.whereareiam.identica.persistence;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Stores the tries {@link me.whereareiam.identica.attempt.Attempts} counts.
 */
public interface AttemptPersistenceService {
	/**
	 * Stores a try.
	 *
	 * @param attemptId id of the try
	 * @param subject   what was tried by whom, hashed
	 * @param at        when, in epoch milliseconds
	 * @param expiresAt when it no longer counts, in epoch milliseconds
	 */
	void insert(@NotNull UUID attemptId, @NotNull String subject, long at, long expiresAt);

	/**
	 * Finds when the latest tries of a subject were made.
	 *
	 * @param subject what was tried by whom, hashed
	 * @param after   only later tries, in epoch milliseconds
	 * @param limit   how many at most
	 * @return the times in epoch milliseconds, the latest first
	 */
	@NotNull List<Long> findLatest(@NotNull String subject, long after, int limit);

	/**
	 * Deletes a try.
	 *
	 * @param attemptId id of the try
	 */
	void delete(@NotNull UUID attemptId);

	/**
	 * Deletes every try of a subject.
	 *
	 * @param subject what was tried by whom, hashed
	 */
	void deleteBySubject(@NotNull String subject);

	/**
	 * Deletes the tries that no longer count.
	 *
	 * @param now current epoch milliseconds
	 */
	void deleteExpired(long now);
}
