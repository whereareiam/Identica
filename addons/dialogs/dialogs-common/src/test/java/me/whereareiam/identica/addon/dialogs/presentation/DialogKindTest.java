package me.whereareiam.identica.addon.dialogs.presentation;

import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed;
import me.whereareiam.keystone.model.Display;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.CREDENTIAL;
import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;


class DialogKindTest {
	private static final String QUOTE = """
			question:
			  errors:
			    login: credential.login
			window:
			  type: NOTICE
			""";
	private static final String WORDS = """
			window:
			  title: "For {@dialogs.general.password}"
			  body: "Identica says: {message}\\n{error}"
			errors:
			  login:
			    attempts-remaining: "Only {remaining} left!"
			""";

	@TempDir
	private Path folder;
	private DialogsTestbed bed;

	@BeforeEach
	void startTheAddon() throws IOException {
		bed = new DialogsTestbed(folder, Map.of("dialogs/quote.yml", QUOTE, "languages/en/dialogs/quote.yml", WORDS));
	}

	@AfterEach
	void stopTheAddon() {
		bed.close();
	}

	@Test
	void showsTheTextsOfTheQuestionWhereTheDialogHasThem() {
		bed.enterWorld();

		send(DialogPart.question("quote", UNKNOWN, List.of(CREDENTIAL.login().invalid(), CREDENTIAL.login().invalid())));

		assertEquals(List.of("show quote: Identica says: Identica | Invalid password. | Identica | Invalid password."), bed.getPlatform().getCalls());
	}

	/**
	 * Only a text the dialog has a word for shows one, with the text's values.
	 */
	@Test
	void showsItsOwnWordForATextOfAnErrorGroup() {
		bed.enterWorld();

		send(DialogPart.question("quote", UNKNOWN, List.of(CREDENTIAL.login().invalid(), CREDENTIAL.login().attemptsRemaining(2))));

		assertEquals("Only 2 left!", bed.getPlatform().getCalls().getFirst().replaceFirst(".* \\| ", ""));
	}

	@Test
	void tellsTheTextsInChatWhenNoFileDefinesTheDialog() {
		bed.enterWorld();

		send(DialogPart.question("missing", UNKNOWN, List.of(CREDENTIAL.login().invalid())));

		assertEquals(List.of(), bed.getPlatform().getCalls());
		assertEquals(List.of("Identica | Invalid password."), bed.getAlice().getAudience().chat());
	}

	/**
	 * Identica takes a question down after the next one is shown, so taking down the earlier one leaves the dialog of
	 * the next open, even when it is the same dialog again.
	 */
	@Test
	void closesOnlyTheDialogThatIsStillOpen() {
		bed.enterWorld();
		var first = bed.getTexts().getService().messenger().send(bed.getAlice(), Display.of(DialogPart.of("quote")));
		var again = bed.getTexts().getService().messenger().send(bed.getAlice(), Display.of(DialogPart.of("quote")));

		first.close();
		assertEquals(2, bed.getPlatform().getCalls().size());
		again.close();
		assertEquals("clear", bed.getPlatform().getCalls().getLast());
	}

	private void send(Display display) {
		bed.getTexts().getService().messenger().send(bed.getAlice(), display);
	}
}
