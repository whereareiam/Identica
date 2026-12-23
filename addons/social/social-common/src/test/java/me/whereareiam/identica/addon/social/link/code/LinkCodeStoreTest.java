package me.whereareiam.identica.addon.social.link.code;

import me.whereareiam.identica.adapter.database.testing.SimultaneousCalls;
import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.database.SocialDatabase;
import me.whereareiam.identica.addon.social.guard.OneTimeCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Link codes")
@Tag("database")
class LinkCodeStoreTest {
	private static final String DATABASES = "me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all";
	private static final int PROXIES = 4;

	private final AtomicLong now = new AtomicLong(1_000);

	@DisplayName("Are found however they are typed, until they expire")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void findsUntilExpiry(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkCodeStore codes = codes(social);
			UUID account = social.account();
			String code = codes.open(account, "discord", 2_000);

			assertEquals(account, codes.findUnclaimed("discord", " " + code.toLowerCase().replace("-", " ")).orElseThrow().getUniqueId());
			assertTrue(codes.findUnclaimed("discord", "AAAA-AAAA").isEmpty());
			assertTrue(codes.findUnclaimed("telegram", code).isEmpty(), "the platform the player did not choose");

			now.set(2_000);

			assertTrue(codes.findUnclaimed("discord", code).isEmpty());
			assertTrue(codes.ofAccount(account).isEmpty());
		}
	}

	@DisplayName("Replace the account's earlier code")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void replacesTheEarlierCode(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkCodeStore codes = codes(social);
			UUID account = social.account();
			String first = codes.open(account, "discord", 2_000);
			String second = codes.open(account, "discord", 2_000);

			assertTrue(codes.findUnclaimed("discord", first).isEmpty());
			assertTrue(codes.findUnclaimed("discord", second).isPresent());
		}
	}

	@DisplayName("Are claimed by one member and used once, even by several proxies at the same moment")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void areClaimedAndUsedOnce(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkCodeStore codes = codes(social);
			UUID account = social.account();
			String code = codes.open(account, "discord", 2_000);
			String hash = OneTimeCode.hash(code);

			List<Boolean> claims = SimultaneousCalls.run(PROXIES, party -> codes.claim(hash, "user" + party, "name" + party));
			LinkCodeEntity claimed = codes.ofAccount(account).orElseThrow();
			List<Boolean> uses = SimultaneousCalls.run(PROXIES, party -> codes.consume(hash));

			assertEquals(1, claims.stream().filter(Boolean::booleanValue).count());
			assertEquals("user" + claims.indexOf(true), claimed.getUserId());
			assertTrue(codes.findUnclaimed("discord", code).isEmpty());
			assertEquals(1, uses.stream().filter(Boolean::booleanValue).count());
			assertFalse(codes.consume(hash));
		}
	}

	private LinkCodeStore codes(SocialDatabase social) {
		return new LinkCodeStore(social.access(LinkCodeEntity.class), () -> Instant.ofEpochMilli(now.get()));
	}
}
