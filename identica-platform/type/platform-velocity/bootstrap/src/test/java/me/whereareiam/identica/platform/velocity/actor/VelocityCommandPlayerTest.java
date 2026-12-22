package me.whereareiam.identica.platform.velocity.actor;

import com.velocitypowered.api.proxy.Player;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Velocity Command Player")
@ExtendWith(MockitoExtension.class)
class VelocityCommandPlayerTest {
	private static final UUID ALICE = UUID.nameUUIDFromBytes("Alice".getBytes());
	private static final Message WELCOME = Message.of("test.welcome");
	private static final Message KICKED = Message.of("test.kicked");

	@Mock
	private Player player;
	@Mock
	private TextService texts;
	@Mock
	private Messenger<Actor, Component> messenger;
	private VelocityCommandPlayer actor;

	@BeforeEach
	void aliceIsConnected() {
		when(player.getUniqueId()).thenReturn(ALICE);
		when(player.getUsername()).thenReturn("Alice");
		when(player.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", 41294));
		actor = new VelocityCommandPlayer(player, texts);
	}

	@DisplayName("Is the connected player, without an account yet")
	@Test
	void isTheConnectedPlayer() {
		assertEquals(ALICE, actor.getUniqueId());
		assertEquals(ALICE, actor.getConnectionUniqueId());
		assertNull(actor.getAccountUniqueId());
		assertEquals("Alice", actor.getUsername());
		assertEquals("127.0.0.1", actor.getIp());
		assertSame(player, actor.getSource());
		assertSame(player, actor.getAudience());
		assertFalse(actor.isConsole());
	}

	@DisplayName("Sends a text through the messenger, which shows it once the client can")
	@Test
	void sendsThroughTheMessenger() {
		when(texts.messenger()).thenReturn(messenger);

		actor.send(WELCOME);

		verify(messenger).send(actor, WELCOME);
	}

	@DisplayName("Disconnects with every reason, worded for the player")
	@Test
	void disconnectsWithTheWordedReasons() {
		when(texts.reason(actor, List.of(KICKED, WELCOME))).thenReturn(Component.text("Kicked"));

		actor.disconnect(List.of(KICKED, WELCOME));

		verify(player).disconnect(Component.text("Kicked"));
	}

	@DisplayName("Reports the client's language, or none until the client reported one")
	@Test
	void reportsTheClientsLanguage() {
		assertEquals(Optional.empty(), actor.getLanguage());

		when(player.getEffectiveLocale()).thenReturn(Locale.GERMAN);
		assertEquals(Optional.of(Locale.GERMAN), actor.getLanguage());
	}

	@DisplayName("Has the permissions Velocity grants, and always a blank one")
	@Test
	void asksVelocityForPermissions() {
		when(player.hasPermission("identica.admin")).thenReturn(true);

		assertTrue(actor.hasPermission("identica.admin"));
		assertFalse(actor.hasPermission("identica.other"));
		assertTrue(actor.hasPermission(" "));
	}
}
