package me.whereareiam.identica.provider.premium.completion;

import me.whereareiam.identica.common.text.testing.RecordingAudience;
import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.provider.premium.GeneratedPremiumMessages;
import me.whereareiam.identica.provider.premium.PremiumConstants;
import me.whereareiam.identica.provider.premium.PremiumMessages;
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
@DisplayName("Premium Completion Texts")
class PremiumCompletionTextsTest {
	private static final PremiumMessages.Completion COMPLETION = new GeneratedPremiumMessages().completion();

	@TempDir
	private Path folder;
	private Path providerFolder;
	private TestPlayer alice;

	@BeforeEach
	void addTheTextsOfTheProvider() {
		TestTexts texts = new TestTexts(folder);
		providerFolder = folder.resolve("providers").resolve(PremiumConstants.PROVIDER_ID);
		texts.getService().add(PremiumConstants.PROVIDER_ID, PremiumMessages.class, providerFolder);
		alice = texts.join("Alice");
	}

	static Stream<Arguments> completions() {
		return Stream.of(
				arguments(COMPLETION.recognition().message("Alice"), "Your existing premium session was reused.", "Session Restored", "Your premium session was reused."),
				arguments(COMPLETION.authentication().message("Alice"), "Welcome back, Alice.", "Verified", "You were authenticated."),
				arguments(COMPLETION.registration().message("Alice"), "Welcome, Alice.", "Registered", "Your premium account is ready."),
				arguments(COMPLETION.migration().message(), "Premium provider migration completed.", "Migrated", "Premium migration completed.")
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
