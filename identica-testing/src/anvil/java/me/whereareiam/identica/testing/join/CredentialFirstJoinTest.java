package me.whereareiam.identica.testing.join;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * A new offline player joins a network whose only provider is Credential.
 */
@Tag("join")
class CredentialFirstJoinTest {
	private static final String PASSWORD = "Secret-123";

	@Test
	@Identica(choice = JourneyChoice.PROMPTED, providers = {Provider.CREDENTIAL, Provider.EXAMPLE})
	void choosesCredentialAndRegistersWhenAsked(ScenarioContext anvil) {
		registersAfterChoosingTheProvider(anvil);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void selectsTheOnlyProviderItselfWhenPickedAutomatically(ScenarioContext anvil) {
		registersWithoutChoosingTheProvider(anvil);
	}

	/**
	 * Alice types her password as soon as the proxy accepts her, while the run that shows the prompt may still hold
	 * her journey. The password waits for that run instead of finding nothing pending.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void registersWithAPasswordTypedBeforeThePrompt(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.command("pass " + PASSWORD)
				.doesNotSee(m -> m.credential().registration().noPending())
				.sees(m -> m.credential().registration().repeatPrompt())
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}

	/**
	 * Alice repeats her password wrongly: Identica tells her and asks for a new password, and she registers with it
	 * and its repetition.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void registersAfterRepeatingThePasswordWrongly(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().registration().repeatPrompt())
				.command("passconfirm Other-456")
				.sees(m -> m.credential().registration().mismatch())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().registration().repeatPrompt())
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void offersTheRegistrationCommandsInTheClientsCommandTree(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.canRun("pass " + PASSWORD)
				.canRun("passconfirm " + PASSWORD);
	}

	@Test
	@Identica(choice = JourneyChoice.PROMPTED, providers = Provider.CREDENTIAL)
	void skipsTheChoiceWhenOnlyOneProviderCanRegister(ScenarioContext anvil) {
		registersWithoutChoosingTheProvider(anvil);
	}

	private void registersWithoutChoosingTheProvider(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}

	private void registersAfterChoosingTheProvider(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.providerChoice().choice(m.anyValue("options")))
				.with(m -> m.credential().description())
				.enroll(Provider.CREDENTIAL)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}
}
