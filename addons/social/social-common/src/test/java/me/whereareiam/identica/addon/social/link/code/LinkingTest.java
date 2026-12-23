package me.whereareiam.identica.addon.social.link.code;

import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.SocialDatabase;
import me.whereareiam.identica.addon.social.guard.OneTimeCode;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.logging.LoggingHelper;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.audience.Audience;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Linking an account")
@Tag("database")
class LinkingTest {
	private static final String DATABASES = "me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all";

	private final InstantSource clock = InstantSource.fixed(Instant.ofEpochMilli(1_000_000_000L));
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final NetworkNews news = mock(NetworkNews.class);
	private final OnlinePlayers players = mock(OnlinePlayers.class);
	private final Platforms platforms = mock(Platforms.class);
	private final CommandButtons buttons = mock(CommandButtons.class);
	private final Identity player = mock(Identity.class);

	private LinkStore links;
	private LinkCodeStore codes;
	private CodeRedemption redemption;
	private CodeAnswer answer;
	private CodeWatch watch;

	@DisplayName("Asks the player in the game who entered the code, and links only once they agree")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void asksInTheGame(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID account = online(social);
			String code = code(account);
			watch.check();
			verify(player, never()).send(any(Message.class));

			assertEquals("ASK_IN_GAME", redeem("1", code).getStatus());
			assertTrue(links.find(account).isEmpty());
			watch.check();
			verify(player).send(messages.link().question().message("name of 1", "Discord", Value.text("confirm"), Value.text("cancel")));

			answer.confirm(player, account);
			assertEquals("1", links.find(account).orElseThrow().getUserId());
			verify(player).send(messages.link().question().linked("name of 1", "Discord"));
		}
	}

	@DisplayName("Gives the code to the first member who enters it")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void belongsToTheFirst(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID account = online(social);
			String code = code(account);

			assertEquals("ASK_IN_GAME", redeem("1", code).getStatus());
			assertEquals("UNKNOWN_CODE", redeem("2", code).getStatus());
			answer.confirm(player, account);

			assertEquals("1", links.find(account).orElseThrow().getUserId());
		}
	}

	@DisplayName("Links nothing when the player says no, or was asked nothing")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void linksNothing(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID account = online(social);
			answer.confirm(player, account);
			String code = code(account);
			answer.confirm(player, account);
			redeem("1", code);

			answer.cancel(player, account);
			answer.confirm(player, account);

			assertTrue(links.find(account).isEmpty());
			verify(news).linkDeclined(any(), any());
			verify(news, never()).linkCreated(any(), any());
		}
	}

	@DisplayName("Keeps to the most accounts a member may have, also when several codes wait for an answer")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void keepsToTheLimit(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID first = online(social);
			UUID second = online(social);
			UUID third = online(social);
			assertEquals("ASK_IN_GAME", redeem("1", code(first)).getStatus());
			assertEquals("ASK_IN_GAME", redeem("1", code(second)).getStatus());

			answer.confirm(player, first);
			answer.confirm(player, second);

			assertEquals(1, links.of(new Member("discord", "1")).size());
			verify(player).send(messages.link().refusal().tooMany("name of 1"));
			assertEquals("TOO_MANY_ACCOUNTS", redeem("1", code(third)).getStatus());
		}
	}

	@DisplayName("Stops a member who guesses codes, even when they guess right in the end")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void stopsGuessing(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			String code = code(online(social));
			for (int i = 0; i < 5; i++) assertEquals("UNKNOWN_CODE", redeem("1", "AAAA-AAA" + (i + 2)).getStatus());

			assertEquals("TOO_MANY_TRIES", redeem("1", code).getStatus());
			assertEquals("ASK_IN_GAME", redeem("2", code).getStatus());
		}
	}

	@DisplayName("Drops the code of a player who left")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void dropsTheCode(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID account = online(social);
			String code = code(account);
			when(players.loggedIn(account)).thenReturn(Optional.empty());

			watch.check();

			assertEquals("UNKNOWN_CODE", redeem("1", code).getStatus());
		}
	}

	private SocialDatabase open(TestDatabase database) {
		SocialDatabase social = SocialDatabase.open(database);
		AccountNames names = mock(AccountNames.class);
		links = new LinkStore(social.access(LinkEntity.class));
		codes = new LinkCodeStore(social.access(LinkCodeEntity.class), clock);
		redemption = new CodeRedemption(codes, links, new DefaultAttempts(new AttemptMemory(), clock::millis), names, () -> 1);
		answer = new CodeAnswer(messages, links, codes, news, names, platforms, () -> 1, clock);
		watch = new CodeWatch(Duration.ofHours(1), codes, platforms, players, messages, buttons, mock(LoggingHelper.class));
		when(platforms.nameOf("discord")).thenReturn("Discord");
		when(player.getAudience()).thenReturn(Audience.empty());
		when(buttons.run(messages.button().confirm(), "social-link-confirm")).thenReturn(Value.text("confirm"));
		when(buttons.run(messages.button().cancel(), "social-link-cancel")).thenReturn(Value.text("cancel"));

		return social;
	}

	private UUID online(SocialDatabase social) {
		UUID account = social.account();
		when(players.loggedIn(account)).thenReturn(Optional.of(player));

		return account;
	}

	private String code(UUID account) {
		String code = codes.open(account, "discord", clock.millis() + Duration.ofMinutes(5).toMillis());
		watch.add(account, OneTimeCode.hash(code));

		return code;
	}

	private NetworkMessage redeem(String user, String code) {
		return redemption.run("discord", BotMessage.builder().user(user).userName("name of " + user).code(code).build()).build();
	}
}
