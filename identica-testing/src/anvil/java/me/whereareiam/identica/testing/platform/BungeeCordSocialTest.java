package me.whereareiam.identica.testing.platform;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Platform;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.fixture.SocialBot;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.testing.fixture.SocialPlayer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The social addon on BungeeCord: a player links their account and confirms a login in Discord.
 */
@Tag("platform")
class BungeeCordSocialTest {
	@Test
	@Identica(platform = Platform.BUNGEECORD, providers = Provider.CREDENTIAL, addons = Addon.SOCIAL)
	void confirmsALoginInDiscord(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice"), bot);
			alice.confirmsLogins();

			Journey login = alice.returnsToTheQuestion();
			NetworkMessage question = bot.receives("login.question");
			assertEquals("OK", bot.answers(question, true).getStatus());
			login.on(LOBBY).sees(m -> m.credential().completion().authentication().message(m.player()));
		}
	}
}
