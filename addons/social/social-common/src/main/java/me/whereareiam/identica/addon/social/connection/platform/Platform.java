package me.whereareiam.identica.addon.social.connection.platform;

import lombok.Getter;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.BotAddress;
import me.whereareiam.identica.addon.social.connection.BotClient;
import me.whereareiam.identica.addon.social.connection.BotConnection;
import me.whereareiam.identica.addon.social.connection.ExchangeKey;
import me.whereareiam.identica.addon.social.connection.Outbox;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.logging.LoggingHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.InstantSource;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A platform and this proxy's connection to its bot, as the settings describe them at the moment. Without a usable
 * connection the addon runs on: links stay, and logins that are confirmed there take a recovery code.
 */
public final class Platform implements AutoCloseable {
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

	@Getter
	private final @NotNull String id;
	private final @NotNull Supplier<String> instance;
	private final @NotNull InstantSource clock;
	private final @NotNull LoggingHelper logger;
	/** What its bot still has to be told, which outlives a connection. */
	@Getter
	private final @NotNull Outbox outbox;

	private volatile @Nullable SocialSettings.Platform settings;
	private volatile @Nullable Opened opened;

	Platform(
			@NotNull String id,
			@NotNull Supplier<String> instance,
			@NotNull InstantSource clock,
			@NotNull LoggingHelper logger
	) {
		this.id = id;
		this.instance = instance;
		this.clock = clock;
		this.logger = logger;
		this.outbox = new Outbox(clock);
	}

	/**
	 * Connects as the settings say, in place of the connection there was.
	 *
	 * @param settings how to reach the bot
	 * @param handler does what the bot asks for
	 */
	synchronized void connect(@NotNull SocialSettings.Platform settings, @NotNull Consumer<BotMessage> handler) {
		close();
		this.settings = settings;
		if (!settings.isEnabled()) return;

		HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
		try {
			BotClient client = new BotClient(
					http,
					BotAddress.parse(settings.getUrl(), settings.isAllowUnencrypted()),
					settings.getNetwork(),
					ExchangeKey.parse(settings.getKey()),
					clock
			);
			BotConnection connection = new BotConnection(client, getName(), settings.networkName(), instance.get(), outbox, handler, logger);
			opened = new Opened(http, connection);
			connection.open();
		} catch (IllegalArgumentException unusable) {
			http.close();
			logger.severe("Identica Social cannot connect to the bot of %s, check platforms.%s in its settings: %s", getName(), id, unusable.getMessage());
		}
	}

	/**
	 * Returns what players read for the platform.
	 *
	 * @return its name in the settings, or its id when it has none there
	 */
	public @NotNull String getName() {
		SocialSettings.Platform current = settings;
		return current == null || current.getName() == null || current.getName().isBlank() ? id : current.getName();
	}

	boolean isEnabled() {
		SocialSettings.Platform current = settings;
		return current != null && current.isEnabled();
	}

	public boolean isReachable() {
		Opened current = opened;
		return current != null && current.connection().isReachable();
	}

	@Override
	public synchronized void close() {
		Opened current = opened;
		opened = null;
		if (current == null) return;

		current.connection().close();
		current.http().shutdownNow();
	}

	private record Opened(HttpClient http, BotConnection connection) {
	}
}
