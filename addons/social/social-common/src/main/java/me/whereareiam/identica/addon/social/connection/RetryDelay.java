package me.whereareiam.identica.addon.social.connection;

import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * How long to wait before the next try: one second after the first failure, twice as long after each further one, and
 * never more than a minute. Belongs to one thread.
 */
final class RetryDelay {
	private static final Duration FIRST = Duration.ofSeconds(1);
	private static final Duration LONGEST = Duration.ofSeconds(60);

	private Duration next = FIRST;

	@NotNull Duration next() {
		Duration delay = next;
		Duration doubled = delay.multipliedBy(2);
		next = doubled.compareTo(LONGEST) > 0 ? LONGEST : doubled;

		return delay;
	}

	void reset() {
		next = FIRST;
	}
}
