package me.whereareiam.identica.addon.social.link;

import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.SocialDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Links")
@Tag("database")
class LinkStoreTest {
	private static final String DATABASES = "me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all";

	@DisplayName("Keep an account's first link and belong to one member only")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void keepsTheFirstLink(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkStore links = new LinkStore(social.access(LinkEntity.class));
			UUID account = social.account();

			assertTrue(links.add(link(account, "1", 10)));
			assertFalse(links.add(link(account, "2", 20)));

			assertEquals("1", links.find(account).orElseThrow().getUserId());
			assertTrue(links.find(account, member("1")).isPresent());
			assertTrue(links.find(account, member("2")).isEmpty());
			assertTrue(links.of(member("2")).isEmpty());
		}
	}

	@DisplayName("Remember notices and blocks")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void remembersNoticesAndBlocks(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkStore links = new LinkStore(social.access(LinkEntity.class));
			UUID account = social.account();
			links.add(link(account, "1", 10));

			links.setNotices(account, false);
			links.setBlocked(account, 30L);
			LinkEntity blocked = links.find(account).orElseThrow();
			links.setBlocked(account, null);

			assertFalse(blocked.isNotices());
			assertEquals(30L, blocked.getBlockedAt());
			assertNull(links.find(account).orElseThrow().getBlockedAt());
		}
	}

	@DisplayName("Are read page by page without missing or repeating one")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void readsPages(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkStore links = new LinkStore(social.access(LinkEntity.class));
			List<UUID> accounts = new ArrayList<>();
			for (int i = 0; i < 7; i++) {
				accounts.add(social.account());
				links.add(link(accounts.get(i), String.valueOf(i / 2), i));
			}

			List<UUID> read = new ArrayList<>();
			List<LinkEntity> page = links.page("discord", "", 3);
			while (!page.isEmpty()) {
				page.forEach(link -> read.add(link.getUniqueId()));
				page = links.page("discord", page.getLast().getUserId(), 3);
			}

			assertEquals(accounts.subList(2, 4), links.of(member("1")).stream().map(LinkEntity::getUniqueId).toList());
			assertEquals(accounts.stream().map(UUID::toString).sorted().toList(), read.stream().map(UUID::toString).sorted().toList());
		}
	}

	@DisplayName("Go with the account")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void goWithTheAccount(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkStore links = new LinkStore(social.access(LinkEntity.class));
			UUID account = social.account();
			links.add(link(account, "1", 10));

			social.deleteAccount(account);

			assertTrue(links.find(account).isEmpty());
		}
	}

	@DisplayName("Tell members with the same id on two platforms apart")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void keepsPlatformsApart(TestDatabase database) {
		try (SocialDatabase social = SocialDatabase.open(database)) {
			LinkStore links = new LinkStore(social.access(LinkEntity.class));
			UUID account = social.account();
			UUID other = social.account();
			links.add(link(account, "1", 10));
			links.add(link(other, "1", 20).toBuilder().platform("telegram").build());

			assertTrue(links.find(account, new Member("telegram", "1")).isEmpty());
			assertEquals(List.of(account), links.of(member("1")).stream().map(LinkEntity::getUniqueId).toList());
			assertEquals(List.of(other), links.page("telegram", "", 3).stream().map(LinkEntity::getUniqueId).toList());
			assertEquals(List.of(account), links.page("discord", "", 1).stream().map(LinkEntity::getUniqueId).toList());
		}
	}

	private static Member member(String user) {
		return new Member("discord", user);
	}

	private static LinkEntity link(UUID account, String user, long linkedAt) {
		return LinkEntity.builder().uniqueId(account).platform("discord").userId(user).userName("name" + user).linkedAt(linkedAt).notices(true).build();
	}
}
