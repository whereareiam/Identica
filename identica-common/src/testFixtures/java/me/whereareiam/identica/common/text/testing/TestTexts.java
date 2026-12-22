package me.whereareiam.identica.common.text.testing;

import lombok.Getter;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.common.text.ClientLifecycle;
import me.whereareiam.identica.common.text.ClientWorlds;
import me.whereareiam.identica.common.text.DefaultTextService;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.connection.ServerJoinedEvent;
import me.whereareiam.identica.event.connection.ServerSwitchingEvent;
import me.whereareiam.identica.event.identity.IdentityAttachedEvent;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.model.config.Settings;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

import static org.mockito.Mockito.mock;

/**
 * Identica's texts in tests: the real text service over a data folder, without a proxy.
 *
 * <pre>{@code
 * TestTexts texts = new TestTexts(folder);
 * texts.getService().add("credential", CredentialMessages.class, folder.resolve("credential"));
 * TestPlayer alice = texts.join("Alice");
 * alice.send(messages.login().invalid());
 * assertEquals(List.of("Identica | Invalid password."), alice.getAudience().chat());
 * }</pre>
 * A test that only checks which text is told compares messages instead, which are equal when their key and values are:
 * {@code verify(identity).send(messages.login().invalid())}.
 */
@Getter
public final class TestTexts {
	private final Settings settings = new Settings();
	private final TestMessengerFactory messengers = new TestMessengerFactory();
	private final DefaultTextService service;
	private final ClientLifecycle clients;
	private boolean loadingScreen;

	/**
	 * Starts the texts of core over a data folder, which gets the files Identica writes.
	 *
	 * @param folder the data folder
	 */
	public TestTexts(@NotNull Path folder) {
		Settings.Language language = new Settings.Language();
		language.setFallback("en");
		language.setClientLanguage(true);
		settings.setLanguage(language);

		EventManager events = mock(EventManager.class);
		ClientWorlds worlds = new ClientWorlds(() -> connectionUniqueId -> loadingScreen);
		Configura configura = Config.builder().format(Format.YAML).build();
		this.service = new DefaultTextService(
				() -> configura,
				folder,
				() -> settings,
				messengers,
				worlds,
				events
		);
		service.initialize();
		this.clients = new ClientLifecycle(worlds, service, events);
	}

	/**
	 * Connects a player who is still logging in, so their client shows no chat yet.
	 *
	 * @param username the player's name
	 * @return the player
	 */
	public @NotNull TestPlayer connect(@NotNull String username) {
		TestPlayer player = new TestPlayer(this, username);
		clients.onIdentityAttached(new IdentityAttachedEvent(player));

		return player;
	}

	/**
	 * Connects a player who is in a server's world.
	 *
	 * @param username the player's name
	 * @return the player
	 */
	public @NotNull TestPlayer join(@NotNull String username) {
		TestPlayer player = connect(username);
		enterWorld(player);

		return player;
	}

	/**
	 * Has a player's client join a server's world.
	 *
	 * @param player the player
	 */
	public void enterWorld(@NotNull TestPlayer player) {
		clients.onServerJoined(new ServerJoinedEvent(player, "lobby"));
	}

	/**
	 * Has a player's client leave its world for another server's.
	 *
	 * @param player the player
	 */
	public void switchServer(@NotNull TestPlayer player) {
		clients.onServerSwitching(new ServerSwitchingEvent(player));
	}

	/**
	 * Disconnects a player.
	 *
	 * @param player the player
	 */
	public void leave(@NotNull TestPlayer player) {
		clients.onIdentityDetached(new IdentityDetachedEvent(player.getUniqueId()));
	}

	/**
	 * Holds every client on the loading screen, or stops holding them there.
	 *
	 * @param held whether they are held
	 */
	public void holdOnLoadingScreen(boolean held) {
		loadingScreen = held;
	}
}
