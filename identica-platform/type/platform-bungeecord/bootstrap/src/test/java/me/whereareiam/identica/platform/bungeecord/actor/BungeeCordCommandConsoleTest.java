package me.whereareiam.identica.platform.bungeecord.actor;

import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.CommandSender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("BungeeCord Command Console")
@ExtendWith(MockitoExtension.class)
class BungeeCordCommandConsoleTest {
	private static final Message RELOADED = Message.of("test.reloaded");

	@Mock
	private CommandSender source;
	@Mock
	private Audience audience;
	@Mock
	private TextService texts;
	@Mock
	private Messenger<Actor, Component> messenger;
	@InjectMocks
	private BungeeCordCommandConsole console;

	@DisplayName("Is the console, with a fixed ID and no language of its own")
	@Test
	void isTheConsole() {
		assertTrue(console.isConsole());
		assertEquals(new UUID(0L, 0L), console.getUniqueId());
		assertEquals("Console", console.getUsername());
		assertEquals(Optional.empty(), console.getLanguage());
		assertSame(source, console.getSource());
		assertSame(audience, console.getAudience());
	}

	@DisplayName("Sends a text through the messenger")
	@Test
	void sendsThroughTheMessenger() {
		when(texts.messenger()).thenReturn(messenger);

		console.send(RELOADED);

		verify(messenger).send(console, RELOADED);
	}

	@DisplayName("Has the permissions BungeeCord grants, and always a blank one")
	@Test
	void asksBungeeCordForPermissions() {
		when(source.hasPermission("identica.admin")).thenReturn(true);

		assertTrue(console.hasPermission("identica.admin"));
		assertFalse(console.hasPermission("identica.other"));
		assertTrue(console.hasPermission(""));
	}
}
