package me.whereareiam.identica.feature.config.migration;

import me.whereareiam.commandant.message.CommandantMessages;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.adapter.command.CommandConfiguration;
import me.whereareiam.identica.common.config.migration.text.TextMigrations;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.identica.common.config.testing.DataDirectory;
import me.whereareiam.identica.common.config.testing.EarlierConfiguration;
import me.whereareiam.identica.common.config.testing.text.ConsoleLines;
import me.whereareiam.identica.common.config.testing.text.LanguageFileIssues;
import me.whereareiam.identica.common.config.testing.text.MarkedTexts;
import me.whereareiam.identica.feature.recognition.config.migration.RecognitionConfigMigrations;
import me.whereareiam.identica.feature.restriction.config.migration.RestrictionConfigMigrations;
import me.whereareiam.identica.feature.restriction.join.config.migration.JoinRestrictionConfigMigrations;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionMessages;
import me.whereareiam.identica.feature.sentinel.config.migration.SentinelConfigMigrations;
import me.whereareiam.identica.feature.sentinel.SentinelMessages;
import me.whereareiam.identica.feature.verification.config.migration.VerificationConfigMigrations;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.identica.text.IdenticaMessages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Upgrades the configuration directories earlier versions left with every configuration migration, and checks that
 * what an admin changed in their texts is in the language files, or named in the console.
 */
@DisplayName("Earlier Texts Upgrade")
class EarlierTextsUpgradeTest {
	private static final List<DataDirectory.Owner> FEATURES = List.of(
			RecognitionConfigMigrations::on,
			RestrictionConfigMigrations::on,
			JoinRestrictionConfigMigrations::on,
			SentinelConfigMigrations::on,
			VerificationConfigMigrations::on
	);
	private static final List<EarlierTexts> TEXTS = List.of(
			EarlierTexts.beside(TextMigrations.class),
			EarlierTexts.beside(CommandConfiguration.class),
			EarlierTexts.beside(JoinRestrictionConfigMigrations.class),
			EarlierTexts.beside(SentinelConfigMigrations.class),
			EarlierTexts.beside(VerificationConfigMigrations.class)
	);
	private static final List<Class<?>> MESSAGES = List.of(
			CommandantMessages.class,
			IdenticaMessages.class,
			JoinRestrictionMessages.class,
			SentinelMessages.class,
			VerificationMessages.class
	);
	private static final List<String> TEXT_DOCUMENTS = List.of(
			"messages",
			"identity/username/messages",
			"features/restriction/join/messages",
			"features/sentinel/messages",
			"features/verification/messages"
	);

	private final ConsoleLines console = new ConsoleLines();

	@TempDir
	Path dataPath;

	@AfterEach
	void closeConsole() {
		console.close();
	}

	static Stream<Arguments> untouched() {
		List<Arguments> layouts = new ArrayList<>(List.of(
				Arguments.of(EarlierConfiguration.RELEASE_221, Format.YAML),
				Arguments.of(EarlierConfiguration.RELEASE_221_JSON, Format.JSON),
				Arguments.of(EarlierConfiguration.RELEASE_301, Format.YAML)
		));
		EarlierConfiguration.DEVELOPMENT_BUILDS.forEach(build -> layouts.add(Arguments.of(build, Format.YAML)));

		return layouts.stream();
	}

	static Stream<Arguments> customised() {
		return Stream.of(
				Arguments.of(EarlierConfiguration.RELEASE_221_CUSTOMISED, Format.YAML),
				Arguments.of(EarlierConfiguration.RELEASE_221_CUSTOMISED_JSON, Format.JSON)
		);
	}

	static Stream<Arguments> layouts() {
		return Stream.concat(untouched(), customised());
	}

	@DisplayName("A directory with untouched texts gets no language file and no warning")
	@ParameterizedTest(name = "{0}")
	@MethodSource("untouched")
	void untouchedTextsAreNoEdits(String layout, Format format) {
		DataDirectory directory = copy(layout, format);

		directory.migrate(FEATURES, TEXTS);

		assertEquals(List.of(), console.getWarnings());
		assertFalse(Files.exists(dataPath.resolve("languages")));
	}

	@DisplayName("The documents that held the texts are gone, and the console names the file each is kept as")
	@ParameterizedTest(name = "{0}")
	@MethodSource("layouts")
	void earlierDocumentsAreKeptAsBackups(String layout, Format format) throws Exception {
		DataDirectory directory = copy(layout, format);
		directory.migrate(FEATURES);
		List<String> documents = TEXT_DOCUMENTS.stream().filter(directory::exists).toList();
		Map<String, String> before = directory.files();

		directory.migrate(FEATURES, TEXTS);

		String extension = directory.getConfigura().extension();
		assertEquals(documents.size(), console.getInfos().size());
		for (String document : documents) {
			assertFalse(directory.exists(document), document);
			Path backup = dataPath.resolve(".strata/backup/identica.texts/v2").resolve(document + extension);
			assertEquals(before.get(document + extension), Files.readString(backup));
			assertTrue(console.getInfos().stream().anyMatch(line -> line.endsWith("is kept as " + backup)), document);
		}
	}

	@DisplayName("Every edited text is in a file Identica reads or named in the console")
	@ParameterizedTest(name = "{0}")
	@MethodSource("layouts")
	void noEditIsLost(String layout, Format format) {
		DataDirectory directory = copy(layout, format);
		MarkedTexts marked = new MarkedTexts(directory);
		TEXT_DOCUMENTS.stream().filter(directory::exists).forEach(marked::mark);

		directory.migrate(FEATURES, TEXTS);

		assertEquals(List.of(), marked.lost(console.getWarnings()));
	}

	@DisplayName("Identica reads every text of the written language files")
	@ParameterizedTest(name = "{0}")
	@MethodSource("layouts")
	void writtenFilesHaveNoIssues(String layout, Format format) {
		DataDirectory directory = copy(layout, format);
		MarkedTexts marked = new MarkedTexts(directory);
		TEXT_DOCUMENTS.stream().filter(directory::exists).forEach(marked::mark);
		directory.migrate(FEATURES, TEXTS);

		assertEquals(List.of(), LanguageFileIssues.of(dataPath.resolve("languages"), directory.getConfigura(), MESSAGES));
	}

	@DisplayName("The pattern for times is written into every text that shows one, also when nothing else changed")
	@Test
	void carriesThePatternOfTimes() {
		DataDirectory directory = copy(EarlierConfiguration.RELEASE_221, Format.YAML);
		directory.write("messages", directory.files().get("messages.yml").replace("dd.MM.yyyy HH:mm:ss", "yyyy-MM-dd 'at' HH:mm"));

		directory.migrate(FEATURES, TEXTS);

		String texts = String.join("\n", directory.files().values());
		assertTrue(texts.contains(", date, yyyy-MM-dd ''at'' HH:mm}"));
		assertFalse(texts.contains("date, dd.MM.yyyy HH:mm:ss}"));
		assertEquals(List.of(), console.getWarnings());
		assertEquals(List.of(), LanguageFileIssues.of(dataPath.resolve("languages"), directory.getConfigura(), MESSAGES));
	}

	@DisplayName("The switches and numbers between the texts of the command help become settings of the commands")
	@Test
	void movesTheSettingsOfTheHelp() {
		DataDirectory directory = copy(EarlierConfiguration.RELEASE_221, Format.YAML);
		directory.write("messages", directory.files().get("messages.yml").replace("commandsPerPage: 7", "commandsPerPage: 12"));

		directory.migrate(FEATURES, TEXTS);

		assertEquals(12, directory.at("commands", "/behavior/help/commandsPerPage").asInt());
		assertEquals(List.of(), console.getWarnings());
	}

	@DisplayName("Every text of an earlier document has a place or is known to have none")
	@ParameterizedTest(name = "{0}")
	@MethodSource("layouts")
	void tablesKnowEveryText(String layout, Format format) {
		DataDirectory directory = copy(layout, format);
		directory.migrate(FEATURES);
		EarlierTextTable table = EarlierTextTable.of(TEXTS);
		Set<String> known = new HashSet<>(table.placed());
		known.addAll(table.getGone());

		assertEquals(List.of(), directory.values().keySet().stream()
				.filter(address -> TEXT_DOCUMENTS.contains(address.substring(0, address.indexOf(':'))))
				.filter(address -> !known.contains(address))
				.toList());
	}

	@DisplayName("Every text the tables name is one a jar ships, and every address has its defaults")
	@Test
	void tablesNameShippedTexts() {
		EarlierTextTable table = EarlierTextTable.of(TEXTS);

		assertEquals(List.of(), LanguageFileIssues.unshipped(table, MESSAGES));
		Set<String> addresses = new HashSet<>(table.placed());
		addresses.addAll(table.getGone());
		addresses.removeAll(table.getDefaults().keySet());
		assertEquals(Set.of(), addresses);
	}

	@DisplayName("Running the migrations again changes nothing")
	@ParameterizedTest(name = "{0}")
	@MethodSource("customised")
	void runningAgainChangesNothing(String layout, Format format) {
		DataDirectory directory = copy(layout, format);
		directory.migrate(FEATURES, TEXTS);
		Map<String, String> migrated = directory.files();

		assertTrue(directory.migrate(FEATURES, TEXTS).getApplied().values().stream().allMatch(List::isEmpty));
		assertEquals(migrated, directory.files());
	}

	private DataDirectory copy(String layout, Format format) {
		EarlierConfiguration.copy(layout, dataPath);

		return new DataDirectory(dataPath, format);
	}
}
