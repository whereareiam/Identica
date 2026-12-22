package me.whereareiam.identica.platform.bungeecord;

import me.whereareiam.configura.Config;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.common.text.ClientLifecycle;
import me.whereareiam.identica.common.text.ClientWorlds;
import me.whereareiam.identica.common.text.DefaultTextService;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.connection.ServerJoinedEvent;
import me.whereareiam.identica.model.config.Settings;
import me.whereareiam.identica.platform.bungeecord.actor.BungeeCordCommandConsole;
import me.whereareiam.identica.platform.bungeecord.actor.BungeeCordCommandPlayer;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.text.TextService;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bungeecord.BungeeAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Runs Identica's texts through Keystone's BungeeCord platform. */
@DisplayName("BungeeCord Messenger Factory")
class BungeeCordMessengerFactoryTest {
	private static final String REQUIRED = "Identica | You must have an active session to use this command.";
	private static final String ANSI_COLOR = "\u001B\\[[0-9;]*m";

	private final SessionMessages messages = new GeneratedSessionMessages();
	private final EventManager events = mock(EventManager.class);
	private final ClientWorlds worlds = new ClientWorlds(() -> connectionUniqueId -> false);
	private final Logger logger = mock(Logger.class);
	private TextService texts;

	@TempDir
	private Path folder;

	@BeforeEach
	void startTexts() {
		Settings settings = new Settings();
		Settings.Language language = new Settings.Language();
		language.setFallback("en");
		settings.setLanguage(language);
		DefaultTextService service = new DefaultTextService(
				() -> Config.builder().format(Format.YAML).build(),
				folder,
				() -> settings,
				new BungeeCordMessengerFactory(plugin(), mock(BungeeAudiences.class)),
				worlds,
				events
		);
		service.initialize();
		texts = service;
	}

	@DisplayName("Shows a player a text once their client joined a server's world")
	@Test
	void showsAPlayerATextInTheWorld() {
		ProxiedPlayer player = mock(ProxiedPlayer.class);
		Audience audience = mock(Audience.class);
		when(player.getUniqueId()).thenReturn(UUID.randomUUID());
		when(player.getName()).thenReturn("Alice");
		BungeeCordCommandPlayer alice = new BungeeCordCommandPlayer(player, audience, texts);

		alice.send(messages.required());
		verify(audience, never()).sendMessage(any(Component.class));

		new ClientLifecycle(worlds, texts, events).onServerJoined(new ServerJoinedEvent(alice, "lobby"));
		assertEquals(List.of(REQUIRED), shownTo(audience));
	}

	@DisplayName("Writes a text for the console to the plugin's log at once")
	@Test
	void writesTheConsoleAText() {
		new BungeeCordCommandConsole(mock(CommandSender.class), mock(Audience.class), texts).send(messages.required());

		ArgumentCaptor<String> line = ArgumentCaptor.forClass(String.class);
		verify(logger).info(line.capture());
		assertEquals(REQUIRED, line.getValue().replaceAll(ANSI_COLOR, ""));
	}

	@DisplayName("Words the reason of a refused connection")
	@Test
	void wordsAReason() {
		assertEquals(REQUIRED, plain(texts.reason(null, List.of(messages.required()))));
	}

	private BungeeCordIdentica plugin() {
		ProxyServer proxy = mock(ProxyServer.class, RETURNS_DEEP_STUBS);
		BungeeCordIdentica plugin = mock(BungeeCordIdentica.class);
		when(plugin.getProxy()).thenReturn(proxy);
		when(plugin.getLogger()).thenReturn(logger);

		return plugin;
	}

	private static List<String> shownTo(Audience audience) {
		ArgumentCaptor<Component> shown = ArgumentCaptor.forClass(Component.class);
		verify(audience).sendMessage(shown.capture());

		return shown.getAllValues().stream().map(BungeeCordMessengerFactoryTest::plain).toList();
	}

	private static String plain(Component component) {
		return PlainTextComponentSerializer.plainText().serialize(component);
	}
}
