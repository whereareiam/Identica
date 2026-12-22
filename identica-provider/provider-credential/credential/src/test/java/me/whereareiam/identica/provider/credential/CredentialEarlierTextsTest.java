package me.whereareiam.identica.provider.credential;

import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.identica.common.config.testing.DataDirectory;
import me.whereareiam.identica.common.config.testing.EarlierConfiguration;
import me.whereareiam.identica.common.config.testing.text.ConsoleLines;
import me.whereareiam.identica.common.config.testing.text.LanguageFileIssues;
import me.whereareiam.identica.common.config.testing.text.MarkedTexts;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Upgrades the folder earlier releases left the provider, as Identica does before it starts the provider.
 */
@DisplayName("Credential Earlier Texts")
class CredentialEarlierTextsTest {
	private static final EarlierTexts TEXTS = EarlierTexts.beside(CredentialProvider.class);
	private static final List<Class<?>> MESSAGES = List.of(IdenticaMessages.class, VerificationMessages.class, CredentialMessages.class);

	private final ConsoleLines console = new ConsoleLines();

	@TempDir
	Path dataPath;

	@AfterEach
	void closeConsole() {
		console.close();
	}

	static Stream<Arguments> releases() {
		return Stream.of(
				Arguments.of(EarlierConfiguration.RELEASE_221, Format.YAML),
				Arguments.of(EarlierConfiguration.RELEASE_221_JSON, Format.JSON),
				Arguments.of(EarlierConfiguration.RELEASE_301, Format.YAML)
		);
	}

	@DisplayName("Untouched texts get no language file and no warning, and their document is kept as a backup")
	@ParameterizedTest(name = "{0}")
	@MethodSource("releases")
	void untouchedTextsAreNoEdits(String layout, Format format) {
		DataDirectory folder = copy(layout, format);

		folder.migrateProvider("credential", TEXTS);

		assertEquals(List.of(), console.getWarnings());
		assertFalse(folder.exists("messages"));
		assertFalse(Files.exists(folder.getPath().resolve("languages")));
		String backup = ".strata/backup/identica.provider.credential.texts/v2/messages" + folder.getConfigura().extension();
		assertTrue(Files.exists(folder.getPath().resolve(backup)));
		assertTrue(console.getInfos().getFirst().endsWith(backup));
	}

	@DisplayName("Every edited text is in the language file, which has no issues, or named in the console")
	@ParameterizedTest(name = "{0}")
	@MethodSource("releases")
	void noEditIsLost(String layout, Format format) {
		DataDirectory folder = copy(layout, format);
		MarkedTexts marked = new MarkedTexts(folder);
		marked.mark("messages");

		folder.migrateProvider("credential", TEXTS);

		assertFalse(folder.exists("messages"));
		assertEquals(List.of(), marked.lost(console.getWarnings()));
		assertEquals(List.of(), LanguageFileIssues.of(folder.getPath().resolve("languages"), folder.getConfigura(), MESSAGES));
	}

	@DisplayName("The table knows every text, and names only texts the provider ships")
	@Test
	void tableIsComplete() {
		EarlierTextTable table = EarlierTextTable.of(List.of(TEXTS));
		Set<String> known = new HashSet<>(table.placed());
		known.addAll(table.getGone());

		assertEquals(List.of(), LanguageFileIssues.unshipped(table, MESSAGES));
		assertEquals(Set.of(), known.stream().filter(address -> !table.getDefaults().containsKey(address)).collect(Collectors.toSet()));
		assertEquals(List.of(), copy(EarlierConfiguration.RELEASE_221, Format.YAML).values().keySet().stream()
				.filter(address -> address.startsWith("messages:") && !address.equals("messages:/_version"))
				.filter(address -> !known.contains(address))
				.toList());
	}

	private DataDirectory copy(String layout, Format format) {
		EarlierConfiguration.copy(layout, dataPath);

		return new DataDirectory(dataPath.resolve("providers/Credential"), format);
	}
}
