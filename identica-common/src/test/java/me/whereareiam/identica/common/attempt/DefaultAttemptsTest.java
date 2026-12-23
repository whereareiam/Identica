package me.whereareiam.identica.common.attempt;

import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.model.attempt.Attempt;
import me.whereareiam.identica.model.attempt.AttemptLimit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Default Attempts")
class DefaultAttemptsTest {
	private static final AttemptLimit LIMIT = AttemptLimit.of("example", 3, Duration.ofMinutes(10));

	private final AtomicLong now = new AtomicLong(1_000_000_000L);
	private final AttemptMemory database = new AttemptMemory();
	private final DefaultAttempts first = new DefaultAttempts(database, now::get);
	private final DefaultAttempts second = new DefaultAttempts(database, now::get);

	@Test
	@DisplayName("Counts the tries of all proxies together, per person and limit")
	void countsForAllProxies() {
		assertTrue(first.take(LIMIT, "alice").isAllowed());
		assertTrue(second.take(LIMIT, "alice").isAllowed());
		assertEquals(Duration.ZERO, second.retryAfter(LIMIT, "alice"));
		assertTrue(first.take(LIMIT, "alice").isAllowed());

		assertFalse(second.take(LIMIT, "alice").isAllowed());
		assertFalse(first.take(LIMIT, "alice").isAllowed());
		assertTrue(first.take(LIMIT, "bob").isAllowed());
		assertTrue(first.take(AttemptLimit.of("other", 3, Duration.ofMinutes(10)), "alice").isAllowed());
	}

	@Test
	@DisplayName("Allows a try again once the first one is older than the period, however often one was refused")
	void allowsAgainAfterThePeriod() {
		first.take(LIMIT, "alice");
		now.addAndGet(60_000);
		first.take(LIMIT, "alice");
		first.take(LIMIT, "alice");

		Attempt refused = first.take(LIMIT, "alice");
		assertEquals(Duration.ofMinutes(9), refused.getRetryAfter());
		now.addAndGet(500);
		assertEquals(Duration.ofMinutes(9), first.take(LIMIT, "alice").getRetryAfter(), "part of a second is rounded up");

		now.addAndGet(Duration.ofMinutes(9).toMillis() - 500);
		assertEquals(Duration.ZERO, second.retryAfter(LIMIT, "alice"));
		assertTrue(second.take(LIMIT, "alice").isAllowed());
		assertFalse(second.take(LIMIT, "alice").isAllowed());
	}

	@Test
	@DisplayName("Does not count a try that was given back, and none once cleared")
	void givesBackAndClears() {
		for (int i = 0; i < 10; i++) first.giveBack(first.take(LIMIT, "alice"));
		for (int i = 0; i < 3; i++) assertTrue(first.take(LIMIT, "alice").isAllowed());
		assertFalse(first.take(LIMIT, "alice").isAllowed());

		second.clear(LIMIT, "alice");

		assertTrue(first.take(LIMIT, "alice").isAllowed());
	}

	@Test
	@DisplayName("Counts nothing for a limit of zero")
	void allowsAnyNumber() {
		AttemptLimit off = AttemptLimit.of("example", 0, Duration.ofMinutes(10));

		for (int i = 0; i < 10; i++) assertTrue(first.take(off, "alice").isAllowed());

		assertEquals(Duration.ZERO, first.retryAfter(off, "alice"));
		assertTrue(database.subjects().isEmpty());
	}

	@Test
	@DisplayName("Stores whom a try counts for only as a hash")
	void hidesWhomItCounts() {
		first.take(LIMIT, "203.0.113.7");

		assertFalse(database.subjects().getFirst().contains("203.0.113.7"));
		assertEquals(64, database.subjects().getFirst().length());
	}
}
