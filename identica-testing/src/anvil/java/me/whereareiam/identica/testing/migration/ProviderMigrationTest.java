package me.whereareiam.identica.testing.migration;

import me.whereareiam.anvil.api.player.model.SessionIdentity;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.environment.yggdrasil.YggdrasilMock;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * The owner of a premium account first registers with a Credential password, then moves the account to Premium
 * with the provider's own command. The account exists in the network's stand-in for Mojang, which verifies the
 * premium login. A player who cannot give that login keeps signing in with Credential.
 */
@Tag("operations")
class ProviderMigrationTest {
	private static final String PASSWORD = "Secret-123";

	@Test
	@Identica(choice = JourneyChoice.PROMPTED)
	void movesACredentialAccountToPremium(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(AUTH)
				.sees(m -> m.providerChoice().choice(m.anyValue("options")))
				.enroll(Provider.CREDENTIAL)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()))
				.command("premium")
				.sees(m -> m.premium().move().confirm())
				.command("premium confirm")
				.kickedWith(m -> m.premium().move().confirmed())
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().migration().message())
				.leave()
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(choice = JourneyChoice.PROMPTED)
	void movesACredentialAccountToPremiumAndBackWithItsExistingPassword(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(AUTH)
				.sees(m -> m.providerChoice().choice(m.anyValue("options")))
				.enroll(Provider.CREDENTIAL)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()))
				.command("premium")
				.sees(m -> m.premium().move().confirm())
				.command("premium confirm")
				.kickedWith(m -> m.premium().move().confirmed())
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().migration().message())
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.command("credential confirm")
				.kickedWith(m -> m.credential().move().confirmed())
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().migration().passwordPrompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().migration().message())
				.doesNotSee(m -> m.migration().cancelled())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * An offline player registered a premium username with Credential and asks to move to Premium. The rejoin asks for
	 * the premium login it cannot give; the join after it cancels the move and signs in with the password instead of
	 * asking for the premium login again.
	 */
	@Test
	@Identica
	void fallsBackToCredentialWhenThePremiumLoginOfAMoveFails(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		yggdrasil.register("Alice");
		Journey alice = Journey.offline(anvil, "Alice").attempt();
		alice.authenticationRequired();

		alice.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.command("premium")
				.sees(m -> m.premium().move().confirm())
				.command("premium confirm")
				.kickedWith(m -> m.premium().move().confirmed());

		alice.attemptAgain().authenticationRequired();

		alice.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.sees(m -> m.migration().cancelled())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}
}
