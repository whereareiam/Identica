package me.whereareiam.identica.addon.dialogs.presentation;

import me.whereareiam.identica.addon.dialogs.Dialogs;
import me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed;
import me.whereareiam.identica.addon.dialogs.testing.RecordingStop;
import me.whereareiam.identica.type.checkpoint.CheckpointPlacement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.CREDENTIAL;
import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;


class DialogButtonsTest {
	private static final String LOGIN = """
			type: MULTI_ACTION
			actions:
			  - label: Log in
			    type: ANSWER
			  - label: Log in again
			    type: COMMAND
			    value: "login $(password)"
			exitAction:
			  label: Leave
			  type: DISCONNECT
			  value: "Bye, {name}!"
			""";

	@TempDir
	private Path folder;
	private DialogsTestbed bed;

	@BeforeEach
	void startTheAddon() throws IOException {
		bed = new DialogsTestbed(folder, Map.of("dialogs/login.yml", LOGIN));
	}

	@AfterEach
	void stopTheAddon() {
		bed.close();
	}

	/**
	 * Only the buttons of the dialog the player has open act: a click naming another dialog, a missing button or a
	 * button that is no command or answer runs nothing.
	 */
	@Test
	void runsOnlyTheAnswerAndCommandButtonsOfTheOpenDialog() {
		open();

		bed.press("login", "0", "Secret-123");
		bed.press("login", "1", "Other-456");
		bed.press("register", "0", "Secret-123");
		bed.press("login", "7", "Secret-123");
		bed.press("login", DialogClicks.EXIT, "Secret-123");
		bed.getPlatform().click(bed.getAlice().getUniqueId(), "identica:dialogs/unknown", DialogClicks.button("login", "0"));

		assertEquals(List.of("run login Secret-123", "run login Other-456"), calls());
	}

	@Test
	void answersNothingInADialogThatAsksNothing() {
		bed.enterWorld();
		Dialogs.get().show(bed.getAlice().getUniqueId(), "login", Map.of());

		bed.press("login", "0", "Secret-123");

		assertEquals(List.of(), calls());
	}

	/**
	 * The disconnect button disconnects with its text worded for the player, and a command click cannot trigger it.
	 */
	@Test
	void disconnectsThroughTheDisconnectButtonOfTheOpenDialog() {
		bed.enterWorld();
		Dialogs.get().show(bed.getAlice().getUniqueId(), "login", Map.of("name", "Alice"));

		bed.press("login", DialogClicks.EXIT, "");
		disconnect("register", DialogClicks.EXIT);
		disconnect("login", "0");
		assertEquals(List.of(), calls());

		disconnect("login", DialogClicks.EXIT);
		assertEquals(List.of("disconnect Bye, Alice!"), calls());
	}

	/**
	 * A held player's answer runs through the checkpoint instead of the proxy's commands.
	 */
	@Test
	void answersThroughTheCheckpointThatHoldsThePlayer() {
		RecordingStop stop = new RecordingStop(bed.getAlice(), CheckpointPlacement.LOADING_SCREEN, null);
		bed.hold(stop);
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());

		bed.press("login", "0", "Secret-123");

		assertEquals(List.of("login Secret-123"), stop.getAnswers());
		assertEquals(List.of(), calls());
	}

	@Test
	void asksAPlayerWhoSwitchesToChatThereUntilTheyLeave() {
		open();

		bed.getPlatform().click(bed.getAlice().getUniqueId(), DialogClicks.CHAT, Map.of());
		assertEquals(List.of("clear"), calls());
		assertEquals(List.of("Identica | Invalid password."), bed.getAlice().getAudience().chat());

		open();
		assertEquals(List.of("clear"), calls());
		assertEquals(2, bed.getAlice().getAudience().chat().size());

		bed.getPlatform().getListener().left(bed.getAlice().getUniqueId());
		open();
		assertEquals(3, bed.getPlatform().getCalls().size());
	}

	private void open() {
		bed.enterWorld();
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().invalid()));
	}

	private void disconnect(String dialog, String button) {
		bed.getPlatform().click(bed.getAlice().getUniqueId(), DialogClicks.DISCONNECT, DialogClicks.button(dialog, button));
	}

	/** What the platform was asked besides showing dialogs. */
	private List<String> calls() {
		return bed.getPlatform().getCalls().stream().filter(call -> !call.startsWith("show ")).toList();
	}
}
