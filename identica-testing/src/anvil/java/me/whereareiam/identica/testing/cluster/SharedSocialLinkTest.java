package me.whereareiam.identica.testing.cluster;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.IdenticaCluster;
import me.whereareiam.identica.testing.fixture.SocialBot;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.testing.fixture.SocialPlayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_A;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_B;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Two proxies of one network, each with its own connection to the bot. A link made through one works through the other,
 * and only the proxy a player is on acts on them.
 */
class SharedSocialLinkTest {
	@Test
	@IdenticaCluster(addons = Addon.SOCIAL)
	void usesALinkThroughBothProxies(ScenarioContext anvil) {
		usesTheLinkThroughBothProxies(anvil);
	}

	@Test
	@IdenticaCluster(replication = false, addons = Addon.SOCIAL)
	void usesALinkThroughBothProxiesThatOnlyShareTheDatabase(ScenarioContext anvil) {
		usesTheLinkThroughBothProxies(anvil);
	}

	private static void usesTheLinkThroughBothProxies(ScenarioContext anvil) {
		try (SocialBot bot = SocialBot.connectedTo(anvil, PROXY_A, PROXY_B)) {
			SocialPlayer alice = SocialPlayer.linked(Journey.offline(anvil, "Alice", PROXY_A), bot);
			UUID account = alice.account();
			alice.confirmsLogins();
			alice.journey().leave();

			Journey throughB = Journey.offline(anvil, "Alice", PROXY_B).join()
					.on(AUTH)
					.sees(m -> m.credential().login().prompt())
					.login(SocialPlayer.PASSWORD);
			NetworkMessage question = bot.receives("login.question");
			assertEquals("OK", bot.answers(question, true).getStatus());
			throughB.on(LOBBY).sees(m -> m.credential().completion().authentication().message(m.player()));

			List<String> kicked = bot.asksEveryProxy("account.kick", account).stream().map(NetworkMessage::getStatus).sorted().toList();
			assertEquals(List.of("NOT_ONLINE", "OK"), kicked);
			throughB.kickedWith(m -> m.social().block().kicked("Discord"));
		}
	}
}
