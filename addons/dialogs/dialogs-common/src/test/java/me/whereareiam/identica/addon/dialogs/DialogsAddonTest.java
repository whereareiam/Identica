package me.whereareiam.identica.addon.dialogs;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.lifecycle.IdenticaShutdownEvent;
import me.whereareiam.identica.type.event.EventOrder;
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
import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;


class DialogsAddonTest {
	private static final String LOGIN = "show credential/login: Welcome back! | Enter your password to continue to the server.";
	private static final String QUESTION = "Identica | Log in with /login <password>";

	@TempDir
	private Path folder;
	private DialogsTestbed bed;

	@BeforeEach
	void startTheAddon() throws IOException {
		bed = new DialogsTestbed(folder, Map.of("display.yml", "credential.login.invalid:\n  dialog: credential/login\n"));
	}

	@AfterEach
	void stopTheAddon() {
		bed.close();
	}

	/**
	 * The dialog shows its own text for each text that asks, with that text's values, and asks one question however
	 * many texts there are.
	 */
	@Test
	void asksAWholeQuestionInOneDialog() {
		bed.enterWorld();

		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().prompt()));
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().invalid(), CREDENTIAL.login().attemptsRemaining(2)));

		assertEquals(List.of(LOGIN, LOGIN + " | Wrong password. Try again. | 2 tries left."), bed.getPlatform().getCalls());
		assertEquals(List.of(), bed.getAlice().getAudience().chat());
	}

	@Test
	void closesTheDialogWhenTheQuestionEnds() {
		bed.enterWorld();
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());

		bed.getPrompts().end(bed.getAlice().getUniqueId(), PASSWORD);

		assertEquals(List.of(LOGIN, "clear"), bed.getPlatform().getCalls());
	}

	/**
	 * A client closes its dialog when it changes servers, so the dialog waits for the first world and comes back in
	 * every later one.
	 */
	@Test
	void showsTheDialogInEveryWorldThePlayerEnters() {
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());
		assertEquals(List.of(), bed.getPlatform().getCalls());

		bed.enterWorld();
		bed.switchServer();
		bed.enterWorld();

		assertEquals(List.of(LOGIN, LOGIN), bed.getPlatform().getCalls());
	}

	@Test
	void leavesAQuestionNoDialogAsksToChat() {
		bed.enterWorld();

		bed.getPrompts().open(bed.getAlice(), UNKNOWN, List.of(CREDENTIAL.login().invalid()));

		// Its display file still shows the text in a dialog of its own.
		assertEquals(List.of(LOGIN + " | Wrong password. Try again."), bed.getPlatform().getCalls());
	}

	@Test
	void leavesAPlayerWhoseClientShowsNoDialogsToChat() {
		bed.enterWorld();
		bed.getPlatform().getSupported().clear();

		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().invalid()));

		assertEquals(List.of(), bed.getPlatform().getCalls());
		assertEquals(List.of("Identica | Invalid password."), bed.getAlice().getAudience().chat());
	}

	@Test
	void showsATextInTheDialogItsDisplayFileNames() {
		bed.enterWorld();

		bed.getAlice().send(CREDENTIAL.login().invalid());

		assertEquals(List.of(LOGIN + " | Wrong password. Try again."), bed.getPlatform().getCalls());
	}

	@Test
	void asksInChatAgainOnceStopped() throws IOException {
		bed.enterWorld();
		bed.close();

		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().invalid()));

		assertEquals(List.of(), bed.getPlatform().getCalls());
		assertEquals(List.of("Identica | Invalid password."), bed.getAlice().getAudience().chat());
		bed = new DialogsTestbed(folder.resolve("again"), Map.of());
	}

	/**
	 * Identica closes its texts at {@link EventOrder#LOW}, so the addon has to be gone by then.
	 */
	@Test
	void stopsBeforeIdenticaClosesItsTexts() {
		bed.enterWorld();
		bed.getEvents().register(new AskingAtShutdown(bed));

		bed.close();

		assertEquals(List.of("Identica | Invalid password."), bed.getAlice().getAudience().chat());
		assertEquals(List.of(), bed.getPlatform().getCalls());
	}

	/**
	 * Asks Alice a question at the moment Identica closes its texts.
	 */
	@RequiredArgsConstructor
	public static final class AskingAtShutdown implements EventListener {
		private final DialogsTestbed bed;

		@IdenticEvent(EventOrder.LOW)
		public void onShutdown(IdenticaShutdownEvent event) {
			bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of(CREDENTIAL.login().invalid()));
		}
	}
}
