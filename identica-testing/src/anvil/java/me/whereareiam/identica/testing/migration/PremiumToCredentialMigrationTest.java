package me.whereareiam.identica.testing.migration;

import me.whereareiam.anvil.api.player.model.SessionIdentity;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.environment.yggdrasil.YggdrasilMock;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * The owner of a premium account moves it to Credential with the provider's own command. Confirming the move
 * never lowers Premium's protection: the rejoin still needs the premium login, and only that login lets the
 * player set a password, which signs them in from then on. An offline client using the premium name is asked to
 * authenticate whether a move is absent, only requested, confirmed or expired. The account exists in the
 * network's stand-in for Mojang, which verifies the premium login.
 */
@Tag("operations")
class PremiumToCredentialMigrationTest {
	private static final String PASSWORD = "Secret-123";
	private static final Duration WINDOW = Duration.ofSeconds(5);

	@Test
	@Identica
	void movesAPremiumAccountToCredentialAndBack(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()))
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.command("credential confirm")
				.kickedWith(m -> m.credential().move().confirmed())
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().migration().prompt())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().migration().repeatPrompt())
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().migration().message())
				.doesNotSee(m -> m.migration().cancelled())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()))
				.command("premium")
				.sees(m -> m.premium().move().confirm())
				.command("premium confirm")
				.kickedWith(m -> m.premium().move().confirmed())
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().migration().message());
	}

	/**
	 * Steve repeats his new password wrongly while moving to Credential: Identica asks for a new password, and he
	 * finishes the move with it and its repetition.
	 */
	@Test
	@Identica
	void movesToCredentialAfterRepeatingThePasswordWrongly(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(LOBBY)
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.command("credential confirm")
				.kickedWith(m -> m.credential().move().confirmed())
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().migration().prompt())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().migration().repeatPrompt())
				.command("passconfirm Other-456")
				.sees(m -> m.credential().migration().mismatch())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().migration().repeatPrompt())
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().migration().message());
	}

	@Test
	@Identica
	void refusesAnOfflineClientUsingThePremiumNameWithoutAPendingMigration(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");
		Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()))
				.leave();

		Journey impostor = Journey.offline(anvil, "Steve", anvil.definition().entrypoint()).attempt();
		impostor.authenticationRequired();
		impostor.attemptAgain().authenticationRequired();
	}

	@Test
	@Identica
	void refusesAnOfflineClientUsingThePremiumNameWhileTheMigrationIsOnlyRequested(
			ScenarioContext anvil,
			YggdrasilMock yggdrasil
	) {
		SessionIdentity account = yggdrasil.register("Steve");
		Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()))
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.leave();

		Journey.offline(anvil, "Steve", anvil.definition().entrypoint()).attempt()
				.authenticationRequired();
	}

	@Test
	@Identica
	void refusesAnOfflineClientUsingThePremiumNameWhileTheMigrationIsConfirmed(
			ScenarioContext anvil,
			YggdrasilMock yggdrasil
	) {
		SessionIdentity account = yggdrasil.register("Steve");
		Journey owner = Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()))
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.command("credential confirm")
				.kickedWith(m -> m.credential().move().confirmed());

		Journey.offline(anvil, "Steve", anvil.definition().entrypoint()).attempt()
				.authenticationRequired();

		owner.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().migration().prompt());
	}

	@Test
	@Identica(configure = ShortMigrationWindow.class)
	void signsInWithPremiumAgainOnceTheConfirmedMigrationExpired(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");

		Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()))
				.command("credential")
				.sees(m -> m.credential().move().confirm())
				.command("credential confirm")
				.kickedWith(m -> m.credential().move().confirmed())
				.waits(WINDOW.plusSeconds(1))
				.rejoin()
				.on(LOBBY)
				.sees(m -> m.premium().completion().authentication().message(m.player()))
				.doesNotSee(m -> m.credential().migration().prompt());
	}

	private static final class ShortMigrationWindow implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.engine().getScenarios().getMigration().setPipelineTtl(WINDOW);
		}
	}
}
