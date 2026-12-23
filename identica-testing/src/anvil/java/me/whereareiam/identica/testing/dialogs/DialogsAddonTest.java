package me.whereareiam.identica.testing.dialogs;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * A player answers Credential's prompts through the dialogs addon's shipped dialogs instead of typing commands.
 */
@Tag("dialogs")
class DialogsAddonTest {
	private static final String PASSWORD = "Secret-123";

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void registersAndLogsInThroughDialogs(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		Journey alice = Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.seesDialog("register-confirm")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration(m.player()))
				.hasNoDialog();

		alice.rejoin()
				.on(AUTH)
				.seesDialog("login")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", "wrong-password"))
				.seesDialog("login")
				.dialogShowsAnswer(m -> m.credential().login().invalid())
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.on(LOBBY)
				.hasNoDialog();
	}

	/**
	 * A dialog shown twice would drop what Alice already typed into the first one.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void showsTheFirstDialogOnce(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.seesNoDialog();
	}

	/**
	 * Alice repeats her password wrongly: the registration dialog comes back with its text for differing passwords,
	 * and she registers with a new password and its repetition.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void registersAfterRepeatingThePasswordWrongly(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.seesDialog("register-confirm")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", "Other-456"))
				.seesDialog("register")
				.dialogShowsAnswer(m -> m.credential().registration().mismatch())
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.seesDialog("register-confirm")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void answersInChatAfterSwitchingToChat(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		ChatButton.addTo(anvil, "register");

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.presses(dialog -> dialog.getExitAction())
				.hasNoDialog()
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().registration().repeatPrompt())
				.seesNoDialog()
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration(m.player()));
	}

	/**
	 * Choosing chat lasts until Alice reconnects: when she comes back, Identica's prompts are dialogs again.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void showsDialogsAgainAfterReconnectingFromChat(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		ChatButton.addTo(anvil, "register");

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.presses(dialog -> dialog.getExitAction())
				.hasNoDialog()
				.register(PASSWORD)
				.on(LOBBY)
				.leave()
				.rejoin()
				.on(AUTH)
				.seesDialog("login")
				.presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD))
				.on(LOBBY)
				.hasNoDialog();
	}

	/**
	 * Alice types her answers in chat while the dialogs are open: each step takes them, the next step's dialog
	 * replaces the previous one, and none is left once she is in.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void followsAnswersTypedInChatWhileADialogIsOpen(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.command("pass " + PASSWORD)
				.seesDialog("register-confirm")
				.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration(m.player()))
				.hasNoDialog();
	}

	/**
	 * The shipped dialogs' Leave button disconnects Alice with its reason.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void leavesThroughTheLeaveButton(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("register")
				.presses(dialog -> dialog.getExitAction())
				.disconnectedBy(dialog -> dialog.getExitAction());
	}
}
