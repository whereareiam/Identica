package me.whereareiam.identica.testing.credential;

import me.whereareiam.anvil.api.player.model.SessionIdentity;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.environment.yggdrasil.YggdrasilMock;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * A network turns {@code engine.scenarios.*.allowResume} off. Players still register and log in on one connection,
 * and a reconnect the login asks for still continues it; only a player who leaves and comes back starts over.
 */
@Tag("account")
class LoginWithoutResumeTest {
	private static final String PASSWORD = "Secret-123";

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = NoResume.class)
	void registersAndLogsInOnOneConnection(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = NoResume.class)
	void startsARegistrationAgainAfterARejoin(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().registration().repeatPrompt())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.doesNotSee(m -> m.credential().registration().repeatPrompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}

	/**
	 * Choosing Premium asks the player to rejoin for the premium login, and that rejoin continues the registration.
	 */
	@Test
	@Identica(choice = JourneyChoice.PROMPTED, configure = NoResume.class)
	void registersWithPremiumAfterTheRequestedRejoin(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(AUTH)
				.sees(m -> m.providerChoice().choice(m.anyValue("options")))
				.enroll(Provider.PREMIUM)
				.kickedWith(m -> m.premium().rejoin())
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()));
	}

	static final class NoResume implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.engine().getScenarios().getAuthentication().setAllowResume(false);
			proxy.engine().getScenarios().getRegistration().setAllowResume(false);
			proxy.engine().getScenarios().getMigration().setAllowResume(false);
		}
	}
}
