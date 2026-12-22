package me.whereareiam.identica.common.config.migration.text;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.common.config.provider.CommandsProvider;
import me.whereareiam.identica.common.config.testing.DataDirectory;
import me.whereareiam.identica.common.config.testing.EarlierConfiguration;
import me.whereareiam.identica.common.config.testing.text.ConsoleLines;
import me.whereareiam.identica.text.EarlierTexts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@DisplayName("Text Migrations")
class TextMigrationsTest {
	private static final List<EarlierTexts> TEXTS = List.of(EarlierTexts.beside(TextMigrations.class));
	private static final String HEADER = "<green>ɪᴅᴇɴᴛɪᴄᴀ";
	private static final String FOOTER = "<dark_gray>discord.arcadeya.com";

	private final ConsoleLines console = new ConsoleLines();
	private DataDirectory directory;
	private ObjectNode messages;

	@TempDir
	Path dataPath;

	@BeforeEach
	void bringTheReleaseIntoItsLastLayout() {
		EarlierConfiguration.copy(EarlierConfiguration.RELEASE_221, dataPath);
		directory = new DataDirectory(dataPath, Format.YAML);
		directory.migrate();
		messages = directory.tree("messages");
		keepTheTextsOfCore();
	}

	@AfterEach
	void closeConsole() {
		console.close();
	}

	@DisplayName("A new directory has nothing to carry over")
	@Test
	void newDirectoryIsLeftAlone(@TempDir Path empty) {
		DataDirectory fresh = new DataDirectory(empty, Format.YAML);

		fresh.migrate(List.of(), TEXTS);

		assertFalse(fresh.exists("languages/en/general"));
		assertEquals(List.of(), console.getInfos());
	}

	@DisplayName("The version stays in the commands document when Identica completes it")
	@Test
	@SuppressWarnings("unchecked")
	void versionIsCarriedThroughRewrite(@TempDir Path empty) {
		Configura previous = Config.configured();
		DataDirectory fresh = new DataDirectory(empty, Format.YAML);
		fresh.migrate(List.of(), TEXTS);

		Config.setConfigured(fresh.getConfigura());
		new CommandsProvider(empty, mock(Registry.class)).get();
		Config.setConfigured(previous);

		assertEquals(2, fresh.at("commands", "/_version").asInt());
		assertFalse(fresh.at("commands", "/commands").isMissingNode());
	}

	@DisplayName("A language file is written complete, with the edits in it")
	@Test
	void writesCompleteFiles() {
		messages.put("prefix", "<red>Mine</red> | ");
		((ObjectNode) messages.get("commands")).put("currentSessionRequired", "{prefix}Log in first.");

		migrate();

		assertEquals("<red>Mine</red> | ", text("general", "/prefix"));
		assertEquals(HEADER, text("general", "/header"));
		assertEquals("{@general.prefix}Log in first.", text("login/session", "/required"));
		assertFalse(text("login/session", "/player-only").isEmpty());
		assertEquals(List.of(), console.getWarnings());
	}

	@DisplayName("A line every screen changed alike becomes the shared one")
	@Test
	void promotesASharedLine() {
		ObjectNode username = directory.tree("identity/username/messages");
		replaceLines(messages, FOOTER, "<gray>play.example.com");
		replaceLines(username, FOOTER, "<gray>play.example.com");
		write("identity/username/messages", username);

		migrate();

		assertEquals("<gray>play.example.com", text("general", "/footer"));
		assertEquals(HEADER, text("general", "/header"));
		assertEquals(List.of("languages/en/general.yml"), written());
		assertEquals(List.of(), console.getWarnings());
	}

	@DisplayName("A line only some screens changed stays in those screens")
	@Test
	void keepsALineOfOneScreen() {
		ArrayNode screen = (ArrayNode) messages.at("/scenarios/authentication/pipelineExpired");
		screen.set(screen.size() - 1, "<gray>play.example.com");

		migrate();

		assertFalse(directory.exists("languages/en/general"));
		String text = text("login/progress", "/expired");
		assertTrue(text.startsWith("{@general.header}\n"), text);
		assertTrue(text.endsWith("MIGRATION {{@general.footer}} other {<gray>play.example.com}}"), text);
	}

	@DisplayName("A text a language file already holds is not overwritten, and the console names the earlier one")
	@Test
	void keepsWhatALanguageFileHolds() {
		directory.write("languages/en/general", "prefix: 'Newer | '\n");
		messages.put("prefix", "Older | ");

		migrate();

		assertEquals("Newer | ", text("general", "/prefix"));
		assertEquals(1, console.getWarnings().size());
		assertTrue(console.getWarnings().getFirst().contains(": /prefix. You find them as they were in " + backup()), console.getWarnings().getFirst());
	}

	@DisplayName("Screens keep their own line when the language file already holds another shared one")
	@Test
	void keepsTheSharedLineOfALanguageFile() {
		directory.write("languages/en/general", "footer: 'Newer'\n");
		ObjectNode username = directory.tree("identity/username/messages");
		replaceLines(messages, FOOTER, "<gray>play.example.com");
		replaceLines(username, FOOTER, "<gray>play.example.com");
		write("identity/username/messages", username);

		migrate();

		assertEquals("Newer", text("general", "/footer"));
		assertTrue(text("login/progress", "/expired").endsWith("\n<gray>play.example.com"));
	}

	@DisplayName("Every scenario whose text a language file replaces is named")
	@Test
	void namesEveryScenario() {
		directory.write("languages/en/login/progress", "expired: 'Newer'\n");
		for (String scenario : List.of("registration", "authentication"))
			((ArrayNode) messages.at("/scenarios/" + scenario + "/pipelineExpired")).set(2, "Too slow");

		migrate();

		String warning = console.getWarnings().getFirst();
		assertTrue(warning.contains(": /scenarios/registration/pipelineExpired, /scenarios/authentication/pipelineExpired. "), warning);
	}

	@DisplayName("A pattern that is none keeps the default, and the console names it")
	@Test
	void namesAnInvalidPattern() {
		((ObjectNode) messages.at("/format/temporal")).put("dateTime", "yyyy bb");

		migrate();

		assertEquals(List.of(), written());
		assertTrue(console.getWarnings().getFirst().contains(": /format/temporal/dateTime. "));
	}

	@DisplayName("A text without a new place is named with its place in the kept file")
	@Test
	void namesWhatHasNoPlace() throws IOException {
		messages.put("motto", "Be nice");
		((ObjectNode) messages.at("/scenarios/authentication")).put("pipelineKick", "Bye");

		migrate();

		assertEquals(1, console.getWarnings().size());
		String warning = console.getWarnings().getFirst();
		assertTrue(warning.contains("/scenarios/authentication/pipelineKick"), warning);
		assertTrue(warning.contains("/motto"), warning);
		assertTrue(warning.endsWith("You find them as they were in " + backup()), warning);
		assertTrue(Files.readString(backup()).contains("Be nice"));
	}

	// The commands and the features name their texts in tables of their own.
	private void keepTheTextsOfCore() {
		((ObjectNode) messages.get("commands")).retain("currentSessionRequired", "enroll");
		messages.retain("prefix", "format", "commands", "engine", "scenarios");
	}

	private void migrate() {
		write("messages", messages);
		directory.migrate(List.of(), TEXTS);
	}

	private void write(String document, ObjectNode tree) {
		directory.write(document, new String(directory.getConfigura().writeNodeBytes(tree), StandardCharsets.UTF_8));
	}

	private Path backup() {
		return dataPath.resolve(".strata/backup/identica.texts/v2/messages.yml");
	}

	private List<String> written() {
		return directory.files().keySet().stream().filter(file -> file.startsWith("languages/")).toList();
	}

	private String text(String file, String pointer) {
		JsonNode text = directory.at("languages/en/" + file, pointer);
		if (!text.isArray()) return text.asText();

		return StreamSupport.stream(text.spliterator(), false).map(JsonNode::asText).collect(Collectors.joining("\n"));
	}

	private static void replaceLines(ObjectNode object, String line, String replacement) {
		for (JsonNode value : object) {
			if (value instanceof ObjectNode nested) replaceLines(nested, line, replacement);
			if (!(value instanceof ArrayNode lines)) continue;

			for (int index = 0; index < lines.size(); index++)
				if (lines.get(index).asText().equals(line)) lines.set(index, replacement);
		}
	}
}
