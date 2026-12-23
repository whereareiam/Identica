package me.whereareiam.identica.addon.social.guard;

import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.addon.social.database.AttemptEntity;
import me.whereareiam.identica.addon.social.database.SocialDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Attempts")
@Tag("database")
class AttemptsTest {
	private final AtomicLong now = new AtomicLong(1_000_000_000L);

	@DisplayName("Are counted for all proxies, per person and kind, until the period is over")
	@ParameterizedTest(name = "{0}")
	@MethodSource("me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all")
	void countsForAllProxies(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			Attempts first = new Attempts(social.access(AttemptEntity.class), () -> Instant.ofEpochMilli(now.get()));
			Attempts second = new Attempts(social.access(AttemptEntity.class), () -> Instant.ofEpochMilli(now.get()));

			for (int i = 0; i < Limit.LINK_CODE.getAmount() - 1; i++) first.count(Limit.LINK_CODE, "1");
			assertFalse(second.isExhausted(Limit.LINK_CODE, "1"));
			second.count(Limit.LINK_CODE, "1");

			assertTrue(first.isExhausted(Limit.LINK_CODE, "1"));
			assertFalse(first.isExhausted(Limit.LINK_CODE, "2"));
			assertFalse(first.isExhausted(Limit.RESET_CODE, "1"));

			now.addAndGet(Limit.LINK_CODE.getPeriod().toMillis());

			assertFalse(first.isExhausted(Limit.LINK_CODE, "1"));
		}
	}
}
