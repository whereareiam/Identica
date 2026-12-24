package me.whereareiam.identica.common.text;

import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.event.lifecycle.IdenticaReloadedEvent;
import me.whereareiam.identica.text.GeneratedIdenticaMessages;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@DisplayName("Default Text Service")
class DefaultTextServiceTest {
	/** Longer than Semantica needs to notice a changed file where the system reports it at once, as Linux does. */
	private static final long WATCH_MILLIS = 1000;
	private static final String REQUIRED = "Identica | You must have an active session to use this command.";

	private final SessionMessages messages = new GeneratedSessionMessages();
	private TestTexts texts;

	@TempDir
	private Path folder;

	@BeforeEach
	void startTexts() {
		texts = new TestTexts(folder);
	}

	@DisplayName("Shows a text with Identica's prefix in the chat of a player in a world")
	@Test
	void showsATextInChat() {
		TestPlayer alice = texts.join("Alice");

		alice.send(messages.required());

		assertEquals(List.of(REQUIRED), alice.getAudience().chat());
	}

	@DisplayName("Tells whether any language has a text, among the defaults and an administrator's own")
	@Test
	void tellsWhetherATextExists() throws IOException {
		assertTrue(texts.getService().has(messages.required().getKey()));
		assertFalse(texts.getService().has("welcome.greeting"));

		Path file = folder.resolve("own/languages/en/welcome.yml");
		Files.createDirectories(file.getParent());
		Files.writeString(file, "greeting: Hello\n");

		assertTrue(new TestTexts(folder.resolve("own")).getService().has("welcome.greeting"));
	}

	@DisplayName("Holds a text until the client joined its first server, and while it switches servers")
	@Test
	void holdsATextWhileTheClientShowsNoWorld() {
		TestPlayer alice = texts.connect("Alice");
		alice.send(messages.required());
		assertEquals(List.of(), alice.getAudience().chat());

		texts.enterWorld(alice);
		assertEquals(List.of(REQUIRED), alice.getAudience().chat());

		texts.switchServer(alice);
		alice.send(messages.playerOnly());
		assertEquals(1, alice.getAudience().chat().size());

		texts.enterWorld(alice);
		assertEquals(2, alice.getAudience().chat().size());
	}

	@DisplayName("Holds a text while the proxy holds the client on the loading screen")
	@Test
	void holdsATextOnTheLoadingScreen() {
		texts.holdOnLoadingScreen(true);
		TestPlayer alice = texts.join("Alice");
		alice.send(messages.required());
		assertEquals(List.of(), alice.getAudience().chat());

		texts.holdOnLoadingScreen(false);
		texts.enterWorld(alice);
		assertEquals(List.of(REQUIRED), alice.getAudience().chat());
	}

	@DisplayName("Drops what waited for a player who left")
	@Test
	void dropsWhatWaitedForAPlayerWhoLeft() {
		TestPlayer alice = texts.connect("Alice");
		alice.send(messages.required());

		texts.leave(alice);
		texts.enterWorld(alice);

		assertEquals(List.of(), alice.getAudience().chat());
	}

	@DisplayName("Shows an admin's text and title after a reload, in the language of the player's client")
	@Test
	void showsAnAdminsTexts() throws IOException {
		TestPlayer alice = texts.join("Alice");
		alice.setClientLanguage(Locale.GERMAN);
		write("languages/de/login/session.yml", "required: '{@general.prefix}Bitte anmelden'\n");
		write("display.yml", "login.session.required:\n  title:\n    title: '{@login.session.required}'\n    subtitle: Hallo\n");
		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));

		alice.send(messages.required());

		assertEquals(List.of("Identica | Bitte anmelden"), alice.getAudience().chat());
		assertTrue(alice.getAudience().titles().containsAll(List.of("Identica | Bitte anmelden", "Hallo")), alice.getAudience().titles()::toString);
	}

	@DisplayName("An admin's own click works, while a tag in a value is shown as it is written")
	@Test
	void keepsAnAdminsClick() throws IOException {
		TestPlayer alice = texts.join("Alice");
		write("languages/en/general.yml", "account-not-found: \"<click:open_url:'https://example.com'>{target}</click>\"\n");
		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));

		alice.send(new GeneratedIdenticaMessages().accountNotFound("<red>Bob"));

		assertEquals(List.of("<red>Bob"), alice.getAudience().chat());
		assertTrue(alice.getAudience().components().getFirst().toString().contains("https://example.com"));
	}

	@DisplayName("Shows everyone the fallback language when the client's language is turned off")
	@Test
	void followsTheLanguageSettings() throws IOException {
		TestPlayer alice = texts.join("Alice");
		alice.setClientLanguage(Locale.GERMAN);
		write("languages/de/login/session.yml", "required: Bitte anmelden\n");
		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));

		texts.getSettings().getLanguage().setClientLanguage(false);
		alice.send(messages.required());
		texts.getSettings().getLanguage().setFallback("de");
		alice.send(messages.required());

		assertEquals(List.of(REQUIRED, "Bitte anmelden"), alice.getAudience().chat());
	}

	@DisplayName("Shows nothing for a text an admin emptied, in the chat, as a title and as a reason")
	@Test
	void showsNothingForAnEmptiedText() throws IOException {
		TestPlayer alice = texts.join("Alice");
		write("languages/en/login/session.yml", "required: ''\nplayer-only: ''\n");
		write("display.yml", "login.session.player-only:\n  title: true\n");
		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));

		alice.send(messages.required());
		alice.send(messages.playerOnly());

		assertEquals(List.of(), alice.getAudience().chat());
		assertEquals(List.of(), alice.getAudience().titles());
		assertEquals(Component.empty(), texts.getService().reason(null, List.of(messages.required())));
	}

	@DisplayName("Words the reasons of a disconnect on lines of their own, also for a connection that is no player yet")
	@Test
	void wordsADisconnect() {
		String reason = PlainTextComponentSerializer.plainText()
				.serialize(texts.getService().reason(null, List.of(messages.required(), messages.playerOnly())));

		assertEquals(REQUIRED + "\nIdentica | This command can only be used by a player.", reason);
	}

	@DisplayName("Writes the files admins edit, and an owner's default display file only once")
	@Test
	void writesTheFilesOfAnOwner() throws IOException {
		Path owner = folder.resolve("owner");
		texts.getService().add("owner", DefaultTextServiceTest.class, owner).close();
		assertTrue(Files.exists(folder.resolve("languages/en")));
		assertEquals("login.session.required:\n  title: true\n", Files.readString(owner.resolve("display.yml")));

		write("owner/display.yml", "{}\n");
		texts.getService().add("owner", DefaultTextServiceTest.class, owner);
		assertEquals("{}\n", Files.readString(owner.resolve("display.yml")));
	}

	@DisplayName("Shows an owner's titles until its texts are closed")
	@Test
	void takesAnOwnersTextsAway() {
		TestPlayer alice = texts.join("Alice");
		var added = texts.getService().add("owner", DefaultTextServiceTest.class, folder.resolve("owner"));
		alice.send(messages.required());
		assertTrue(alice.getAudience().titles().contains(REQUIRED));
		int shown = alice.getAudience().titles().size();

		added.close();
		alice.send(messages.required());
		assertEquals(shown, alice.getAudience().titles().size());
		assertEquals(2, alice.getAudience().chat().size());
	}

	@DisplayName("Lets the display file added last win a text also after a reload")
	@Test
	void keepsTheOrderOfDisplayFilesOnAReload() throws IOException {
		TestPlayer alice = texts.join("Alice");
		for (String owner : List.of("first", "second", "third", "last")) {
			write(owner + "/display.yml", "login.session.required:\n  title: " + owner + "\n");
			texts.getService().add(owner, DefaultTextServiceTest.class, folder.resolve(owner));
		}

		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));
		alice.send(messages.required());

		assertTrue(alice.getAudience().titles().contains("last"), alice.getAudience().titles()::toString);
	}

	@DisplayName("Reads a changed file only on a reload")
	@Test
	void readsAChangedFileOnlyOnAReload() throws IOException, InterruptedException {
		write("languages/en/login/session.yml", "required: Before\n");
		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));

		write("languages/en/login/session.yml", "required: After\n");
		Thread.sleep(WATCH_MILLIS);
		assertEquals("Before", reason());

		texts.getService().onReloaded(mock(IdenticaReloadedEvent.class));
		assertEquals("After", reason());
	}

	private String reason() {
		return PlainTextComponentSerializer.plainText().serialize(texts.getService().reason(null, List.of(messages.required())));
	}

	private void write(String file, String content) throws IOException {
		Path path = folder.resolve(file);
		Files.createDirectories(path.getParent());
		Files.writeString(path, content);
	}
}
