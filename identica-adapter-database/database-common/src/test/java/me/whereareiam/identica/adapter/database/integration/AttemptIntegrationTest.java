package me.whereareiam.identica.adapter.database.integration;

import com.google.inject.util.Providers;
import me.whereareiam.dialectica.Dialectica;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.adapter.database.DefaultAttemptPersistenceService;
import me.whereareiam.identica.adapter.database.DefaultDatabaseService;
import me.whereareiam.identica.adapter.database.entity.attempt.AttemptEntity;
import me.whereareiam.identica.adapter.database.testing.SimultaneousCalls;
import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.model.attempt.AttemptLimit;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Attempts in the database")
@Tag("database")
class AttemptIntegrationTest {
	private static final AttemptLimit LIMIT = AttemptLimit.of("example", 5, Duration.ofMinutes(10));

	@DisplayName("Finds the latest tries of one subject and deletes them one by one, together and once expired")
	@ParameterizedTest(name = "{0}")
	@MethodSource("me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all")
	void storesTries(TestDatabase database) {
		database.reset();
		DefaultDatabaseService service = database.open();
		try {
			DefaultAttemptPersistenceService attempts = attempts(service.getJdbi());
			UUID newest = UUID.randomUUID();
			attempts.insert(UUID.randomUUID(), "alice", 10, 110);
			attempts.insert(newest, "alice", 30, 130);
			attempts.insert(UUID.randomUUID(), "alice", 20, 120);
			attempts.insert(UUID.randomUUID(), "bob", 25, 125);

			assertEquals(List.of(30L, 20L), attempts.findLatest("alice", 0, 2));
			assertEquals(List.of(30L, 20L), attempts.findLatest("alice", 10, 5));

			attempts.delete(newest);
			attempts.deleteExpired(120);
			assertEquals(List.of(20L), attempts.findLatest("alice", 0, 5));

			attempts.deleteBySubject("alice");
			assertEquals(List.of(), attempts.findLatest("alice", 0, 5));
			assertEquals(List.of(25L), attempts.findLatest("bob", 0, 5));
		} finally {
			TestDatabase.close(service);
		}
	}

	@DisplayName("Never allows more tries than the limit when several proxies take them at once")
	@ParameterizedTest(name = "{0}")
	@MethodSource("me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all")
	void limitsSimultaneousTries(TestDatabase database) {
		database.reset();
		DefaultDatabaseService service = database.open();
		try {
			DefaultAttempts attempts = new DefaultAttempts(attempts(service.getJdbi()));

			List<Boolean> allowed = SimultaneousCalls.run(8, proxy -> attempts.take(LIMIT, "alice").isAllowed());

			assertTrue(allowed.stream().filter(Boolean::booleanValue).count() <= LIMIT.getAmount(), "allowed: " + allowed);
			while (attempts.take(LIMIT, "alice").isAllowed()) assertFalse(attempts.retryAfter(LIMIT, "alice").isNegative());
			assertEquals(LIMIT.getAmount(), count(service.getJdbi()));
		} finally {
			TestDatabase.close(service);
		}
	}

	private static DefaultAttemptPersistenceService attempts(Jdbi jdbi) {
		return new DefaultAttemptPersistenceService(Providers.of(EntityAccess.of(jdbi, Dialectica.entity(AttemptEntity.class))));
	}

	private static long count(Jdbi jdbi) {
		return jdbi.withHandle(handle -> handle.createQuery("SELECT COUNT(*) FROM identica_attempts").mapTo(Long.class).one());
	}
}
