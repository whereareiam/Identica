package me.whereareiam.identica.provider.credential.completion;

import me.whereareiam.identica.common.text.testing.RecordingAudience;
import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.provider.credential.CredentialConstants;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * The completion texts as a player's client shows them with the {@code display.yml} the provider ships.
 */
@DisplayName("Credential Completion Texts")
class CredentialCompletionTextsTest {
	private static final CredentialMessages.Completion COMPLETION = new GeneratedCredentialMessages().completion();

	@TempDir
	private Path folder;
	private Path providerFolder;
	private TestPlayer alice;

	@BeforeEach
	void addTheTextsOfTheProvider() {
		TestTexts texts = new TestTexts(folder);
		providerFolder = folder.resolve("providers").resolve(CredentialConstants.PROVIDER_ID);
		texts.getService().add(CredentialConstants.PROVIDER_ID, CredentialMessages.class, providerFolder);
		alice = texts.join("Alice");
	}

	static Stream<Arguments> completions() {
		return Stream.of(
				arguments(COMPLETION.recognition().message("Alice"), "Your existing session was reused.", "Session Restored", "Your session was reused."),
				arguments(COMPLETION.authentication().message("Alice"), "Welcome back, Alice.", "Signed In", "You were authenticated."),
				arguments(COMPLETION.registration().message("Alice"), "Welcome, Alice.", "Registered", "You were registered."),
				arguments(COMPLETION.migration().message(), "Credential provider migration completed.", "Migrated", "Credential migration completed.")
		);
	}

	@DisplayName("A completion shows its chat text, and the title and subtitle of the shipped display file")
	@ParameterizedTest(name = "{0}")
	@MethodSource("completions")
	void showsTheTitleOfACompletion(Message completion, String chat, String title, String subtitle) {
		alice.send(completion);

		RecordingAudience audience = alice.getAudience();
		String shown = audience.chat() + " " + audience.titles();
		assertEquals(1, audience.chat().size());
		assertTrue(audience.chat().getFirst().contains(chat), shown);
		assertEquals(Set.of(title, subtitle), Set.copyOf(audience.titles()));
		assertFalse(shown.contains("{") || shown.contains("}"), shown);
	}

	@DisplayName("A completed migration is announced without the welcome of a login")
	@Test
	void announcesAMigrationWithoutAWelcome() {
		alice.send(COMPLETION.migration().message());

		assertFalse(alice.getAudience().chat().getFirst().contains("Welcome back"));
	}

	@DisplayName("The shipped display file gives a title to these completions and to nothing else")
	@Test
	void shipsATitleForEveryCompletion() throws IOException {
		Set<String> shipped = Files.readAllLines(providerFolder.resolve("display.yml")).stream()
				.filter(line -> line.matches("[^\\s#].*:"))
				.map(line -> line.substring(0, line.length() - 1))
				.collect(Collectors.toSet());

		assertEquals(completions().map(row -> ((Message) row.get()[0]).getKey()).collect(Collectors.toSet()), shipped);
	}
}
