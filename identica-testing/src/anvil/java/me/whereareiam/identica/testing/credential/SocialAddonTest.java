package me.whereareiam.identica.testing.credential;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.fixture.SocialBot;
import me.whereareiam.identica.testing.fixture.SocialPlayer;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A player links their account to Discord through the social addon and uses it from there.
 */
@Tag("account")
class SocialAddonTest {
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void linksAndUnlinksAnAccount(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);

			NetworkMessage shown = bot.asks("account.show", null);
			assertEquals("Alice", shown.getAccounts().getFirst().getName());
			assertTrue(shown.getAccounts().getFirst().getOnline());

			assertEquals("OK", bot.asks("account.unlink", alice.account()).getStatus());
			assertEquals("NOT_LINKED", bot.asks("account.kick", alice.account()).getStatus());
			alice.journey().command("link remove").sees(m -> m.social().link().refusal().missing());
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void unlinksOnceThePlayerConfirmsIt(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);

			alice.asksToUnlink()
					.command("link remove cancel")
					.sees(m -> m.social().link().removal().kept())
					.command("link remove confirm")
					.sees(m -> m.social().link().removal().nothing("/link remove"));
			assertEquals("Alice", bot.asks("account.show", null).getAccounts().getFirst().getName());

			alice.asksToUnlink()
					.command("link remove confirm")
					.sees(m -> m.social().link().removal().removed());
			bot.receives("link.removed");
		}
	}

	/**
	 * Alice uses an authenticator app, so whoever finds her game unattended cannot remove the link. Without the app, a
	 * recovery code does it.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL, configure = Authenticator.ShortPeriod.class)
	void unlinksAProtectedAccountOnlyWithACode(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			SocialPlayer.Protected protection = alice.usesAnAuthenticator();

			alice.asksToUnlink()
					.command("link remove confirm")
					.sees(m -> m.social().link().removal().code("/link remove confirm"))
					.command("link remove confirm " + protection.app().wrongCode())
					.sees(m -> m.verification().invalidCode());
			assertEquals("Alice", bot.asks("account.show", null).getAccounts().getFirst().getName());
			alice.journey()
					.command("link remove confirm " + protection.app().nextCode())
					.sees(m -> m.social().link().removal().removed());
			bot.receives("link.removed");

			alice.links().asksToUnlink()
					.command("link remove confirm " + protection.recoveryCode())
					.sees(m -> m.social().link().removal().removed());
			bot.receives("link.removed");
		}
	}

	/**
	 * Whoever guesses codes on Alice's account gets no new tries by taking another command.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL, configure = Authenticator.ShortPeriod.class)
	void countsTheWrongCodesOfEveryCommandTogether(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			Authenticator app = alice.usesAnAuthenticator().app();

			Journey journey = alice.asksToUnlink();
			for (int i = 0; i < 4; i++)
				journey.command("link remove confirm " + app.wrongCode()).sees(m -> m.verification().invalidCode());
			journey.command("2fa disable totp")
					.sees(m -> m.verification().method().confirmDisable(Authenticator.NAME))
					.command("2fa confirm " + app.wrongCode())
					.sees(m -> m.verification().tooManyWrongCodes(0).with("seconds", m.any("seconds")))
					.command("link remove confirm " + app.nextCode())
					.sees(m -> m.verification().tooManyWrongCodes(0).with("seconds", m.any("seconds")));
			assertEquals("Alice", bot.asks("account.show", null).getAccounts().getFirst().getName());
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void takesACodeOnlyOnce(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.registered(Journey.offline(anvil, "Alice"), bot);
			String code = alice.code();

			assertEquals("ASK_IN_GAME", bot.asks(SocialBot.request("link.redeem", null).code(code).build()).getStatus());
			assertEquals("UNKNOWN_CODE", bot.asks(SocialBot.request("link.redeem", null).code(code).build()).getStatus());
			alice.journey()
					.sees(m -> m.social().link().question().message(SocialBot.MEMBER_NAME, "Discord", m.anyValue("confirm"), m.anyValue("cancel")))
					.command("link cancel")
					.sees(m -> m.social().link().question().cancelled())
					.command("link confirm")
					.sees(m -> m.social().link().code().expired());
			bot.receives("link.declined");
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void linksToThePlatformThePlayerChooses(ScenarioContext anvil) {
		try (SocialBot discord = SocialBot.connectedTo(anvil, PROXY); SocialBot telegram = SocialBot.connectedAs("telegram", "Telegram", anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.registered(Journey.offline(anvil, "Alice"), discord);
			String code = alice.journey()
					.command("link")
					.sees(m -> m.social().link().platform().choose(m.anyValue("options")))
					.command("link telegram")
					.sees(m -> m.social().link().code().message("Telegram", m.any("code"), 5, Value.nested(m.social().link().code().copy())))
					.reads("code");

			assertEquals("UNKNOWN_CODE", discord.asks(SocialBot.request("link.redeem", null).code(code).build()).getStatus());
			assertEquals("ASK_IN_GAME", telegram.asks(SocialBot.request("link.redeem", null).code(code).build()).getStatus());
			alice.journey()
					.sees(m -> m.social().link().question().message(SocialBot.MEMBER_NAME, "Telegram", m.anyValue("confirm"), m.anyValue("cancel")))
					.command("link confirm")
					.sees(m -> m.social().link().question().linked(SocialBot.MEMBER_NAME, "Telegram"));
			telegram.receives("link.created");

			assertEquals("NOT_LINKED", discord.asks("account.kick", alice.account()).getStatus());
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void letsAPlayerInOnceTheLoginIsConfirmedInDiscord(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			alice.confirmsLogins();

			Journey login = alice.returnsToTheQuestion()
					.sees(m -> m.social().confirmation().login().message("Discord", "/2fa confirm"))
					.remainsOn(AUTH);
			NetworkMessage question = bot.receives("login.question");
			assertEquals("Alice", question.getAccount().getName());
			assertEquals("OK", bot.answers(question, true).getStatus());
			login.on(LOBBY).sees(m -> m.credential().completion().authentication().message(m.player()));
			assertEquals("NOT_WAITING", bot.answers(question, true).getStatus());

			alice.returnsToTheQuestion().sees(m -> m.social().confirmation().login().message("Discord", "/2fa confirm"));
			bot.answers(bot.receives("login.question"), false);
			login.kickedWith(m -> m.social().confirmation().login().refused("Discord"));
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void takesOnlyARecoveryCodeWhileTheBotIsAway(ScenarioContext anvil) {
		SocialBot bot = SocialBot.connectedTo(anvil, PROXY);
		SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
		String recoveryCode = alice.confirmsLogins();
		bot.close();

		alice.returnsToTheQuestion()
				.seesText("Discord cannot be reached")
				.remainsOn(AUTH)
				.command("2fa confirm " + recoveryCode)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void keepsABlockedAccountOutUntilItIsUnblocked(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			UUID account = alice.account();

			assertEquals("OK", bot.asks("account.block", account).getStatus());
			alice.journey().kickedWith(m -> m.social().block().screen("Discord"));
			alice.journey().attemptAgain().kickedWith(m -> m.social().block().screen("Discord"));

			assertEquals("OK", bot.asks("account.unblock", account).getStatus());
			alice.journey().rejoin().on(AUTH).sees(m -> m.credential().login().prompt());
		}
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void choosesANewPasswordWithACodeFromDiscord(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			NetworkMessage issued = bot.asks("password.reset", alice.account());
			assertEquals("OK", issued.getStatus());

			alice.journey().leave().rejoin()
					.on(AUTH)
					.sees(m -> m.credential().login().prompt())
					.command("resetpassword " + issued.getCode() + " Changed-456")
					.sees(m -> m.social().password().changed())
					.login("Changed-456")
					.on(LOBBY)
					.sees(m -> m.credential().completion().authentication().message(m.player()));
		}
	}
}
