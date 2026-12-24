package me.whereareiam.identica.addon.dialogs;

import me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


class DialogsServiceTest {
	private static final String EVENT = """
			window:
			  type: NOTICE
			""";

	private static final String WORDS = "window:\n  body: \"Hello, {name}!\"\n";

	@TempDir
	private Path folder;
	private DialogsTestbed bed;

	@BeforeEach
	void startTheAddon() throws IOException {
		bed = new DialogsTestbed(folder, Map.of("dialogs/event.yml", EVENT, "languages/en/dialogs/event.yml", WORDS));
	}

	@AfterEach
	void stopTheAddon() {
		bed.close();
	}

	@Test
	void showsADialogWithTheValuesAsTheyAreAndClearsItOnce() {
		bed.enterWorld();
		UUID alice = bed.getAlice().getUniqueId();

		Dialogs.get().show(alice, "event", Map.of("name", "<red>Alice"));
		Dialogs.get().clear(alice);
		Dialogs.get().clear(alice);

		assertEquals(List.of("show event: Hello, <red>Alice!", "clear"), bed.getPlatform().getCalls());
	}

	@Test
	void showsADialogOnceTheClientIsInAWorld() {
		Dialogs.get().show(bed.getAlice().getUniqueId(), "event", Map.of("name", "Alice"));
		assertEquals(List.of(), bed.getPlatform().getCalls());

		bed.enterWorld();
		assertEquals(List.of("show event: Hello, Alice!"), bed.getPlatform().getCalls());
	}

	@Test
	void refusesADialogNoFileDefines() {
		assertThrows(IllegalArgumentException.class, () -> Dialogs.get().show(bed.getAlice().getUniqueId(), "missing", Map.of()));
	}
}
