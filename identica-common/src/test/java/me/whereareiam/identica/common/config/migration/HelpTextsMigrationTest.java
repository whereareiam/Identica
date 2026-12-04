package me.whereareiam.identica.common.config.migration;

import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.common.config.testing.DataDirectory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Help Texts Migration")
class HelpTextsMigrationTest {
	@TempDir
	Path dataPath;

	@DisplayName("Replaces the help's and the page line's defaults with the new defaults")
	@Test
	void defaultsBecomeTheNewDefaults() {
		DataDirectory directory = new DataDirectory(dataPath, Format.YAML);
		directory.write("messages", """
				commands:
				  pagination:
				    showPaginationIfOnePage: false
				    format: "\\n {previous}<white>Pagination</white> <gray>[{current}/{max}]</gray>{next} \\n"
				    showPreviousEvenIfFirst: false
				    previousTagFormat: "<red><click:run_command:/identica help {previousPage}>«</red> "
				    showNextEvenIfLast: false
				    nextTagFormat: " <green><click:run_command:/identica help {nextPage}>»</green>"
				  help:
				    format:
				    - " "
				    - " <green><bold>Identica</bold> <white>Command help"
				    - " "
				    - "{commands}"
				    - "{pagination}"
				    commandFormat: "  <yellow>/{command}{arguments}</yellow> <dark_gray>- <white>{description}"
				    noCommands: "  <red>No commands found</red>"
				    commandsPerPage: 7
				    argumentFormat:
				      argument: "<gray>[{argument}]</gray>"
				      optionalArgument: "<gray>({argument})</gray>"
				""");

		directory.migrate(new HelpTextsMigration(".yml"));

		assertEquals("""
				commands:
				  pagination:
				    line: "\\n {previous}<white>Pagination</white> <gray>[{current}/{max}]</gray>{next} \\n"
				    showIfOnePage: false
				    showPreviousOnFirst: false
				    showNextOnLast: false
				    previous: "<red>«</red> "
				    next: " <green>»</green>"
				  help:
				    commandsPerPage: 7
				    title:
				      - " "
				      - " <green><bold>{host}</bold> <white>Command help"
				      - " "
				    command: "  <yellow>/{command}{arguments}</yellow> <dark_gray>- <white>{description}"
				    empty: "  <red>No commands found</red>"
				    argument: "<gray>[{name}]</gray>"
				    optionalArgument: "<gray>({name})</gray>"
				""", directory.files().get("messages.yml"));
	}

	@DisplayName("Keeps what an administrator wrote, as the new texts word it")
	@Test
	void customTextsAreConverted() {
		DataDirectory directory = new DataDirectory(dataPath, Format.YAML);
		directory.write("messages", """
				commands:
				  pagination:
				    previousTagFormat: "<aqua><click:run_command:/identica help {previousPage}>[{previousPage}]</click></aqua>"
				  help:
				    format:
				    - "<gold>Help</gold>"
				    - "{commands}"
				    - "<gray>end</gray>"
				    argumentFormat:
				      argument: "<{argument}>"
				  admin:
				    sessions:
				      listing:
				        body:
				        - "Sessions"
				        - "{entries}"
				        - "{pagination}"
				        - "Pages: {pagination}"
				""");

		directory.migrate(new HelpTextsMigration(".yml"));

		assertEquals("""
				commands:
				  pagination:
				    previous: "<aqua>[{page}]</aqua>"
				  help:
				    title:
				      - "<gold>Help</gold>"
				    argument: "<{name}>"
				  admin:
				    sessions:
				      listing:
				        body:
				          - "Sessions"
				          - "{entries}"
				          - "Pages: "
				""", directory.files().get("messages.yml"));
	}

	@DisplayName("Leaves a document without the old texts as it is")
	@Test
	void newTextsAreKept() {
		DataDirectory directory = new DataDirectory(dataPath, Format.YAML);
		String messages = """
				commands:
				  help:
				    title:
				    - "Help"
				""";
		directory.write("messages", messages);

		directory.migrate(new HelpTextsMigration(".yml"));

		assertEquals(messages, directory.files().get("messages.yml"));
	}
}
