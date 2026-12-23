package me.whereareiam.identica.attempt;

import me.whereareiam.identica.model.attempt.Attempt;
import me.whereareiam.identica.model.attempt.AttemptLimit;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * Limits how often something may be tried, such as guessing a code. The tries are counted in the database, so
 * reconnecting, another proxy that shares it, or a restart does not start the count anew. Whom a try counts for is
 * stored only as a hash, and only while the try counts.
 *
 * <p>Take a try before checking what was entered. Tries made at the same moment on several proxies then count for
 * each other, and no more than the limit allows are ever checked.</p>
 *
 * <pre>{@code
 * Attempt attempt = attempts.take(LIMIT, member);
 * if (!attempt.isAllowed()) return tooMany(attempt.getRetryAfter());
 * if (!codes.matches(code)) return wrongCode();
 *
 * attempts.clear(LIMIT, member);
 * }</pre>
 */
public interface Attempts {
	/**
	 * Takes one of the tries a limit allows. A refused try does not count, so it does not prolong the wait.
	 *
	 * @param limit the limit
	 * @param who   whom it counts for, such as an account's unique id
	 * @return whether the try may go ahead
	 */
	@NotNull Attempt take(@NotNull AttemptLimit limit, @NotNull String who);

	/**
	 * Gives a try back that should not count after all, such as one that was not wrong.
	 *
	 * @param attempt the try
	 */
	void giveBack(@NotNull Attempt attempt);

	/**
	 * Forgets every try counted for someone.
	 *
	 * @param limit the limit
	 * @param who   whom they count for
	 */
	void clear(@NotNull AttemptLimit limit, @NotNull String who);

	/**
	 * Tells how long someone has to wait for another try.
	 *
	 * @param limit the limit
	 * @param who   whom it counts for
	 * @return the time left in whole seconds, or zero when a try is allowed now
	 */
	@NotNull Duration retryAfter(@NotNull AttemptLimit limit, @NotNull String who);
}
