package me.whereareiam.identica.addon.social.connection.platform;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.logging.LoggingHelper;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * The platforms of the settings, in their order. A link may name one that is gone from there: it stays, and counts as
 * linked to a platform that cannot be reached.
 */
@RequiredArgsConstructor
public final class Platforms implements AutoCloseable {
	private static final Pattern ID = Pattern.compile("[a-z0-9-]{1,32}");

	private final @NotNull Supplier<String> instance;
	private final @NotNull InstantSource clock;
	private final @NotNull LoggingHelper logger;

	private volatile Map<String, Platform> platforms = Map.of();

	/**
	 * Connects every platform as the settings say, in place of the connections there were.
	 *
	 * @param settings the platforms by their ids
	 * @param handler does what the bot of a platform, named by its id, asks for
	 */
	public synchronized void connect(@NotNull Map<String, SocialSettings.Platform> settings, @NotNull BiConsumer<String, BotMessage> handler) {
		Map<String, Platform> before = platforms;
		Map<String, Platform> now = new LinkedHashMap<>();
		settings.keySet().stream().filter(this::isUsable).forEach(id -> {
			Platform kept = before.get(id);
			now.put(id, kept != null ? kept : new Platform(id, instance, clock, logger));
		});

		platforms = now;
		before.values().stream().filter(platform -> !now.containsValue(platform)).forEach(Platform::close);
		now.forEach((id, platform) -> platform.connect(settings.get(id), message -> handler.accept(id, message)));
		if (enabled().isEmpty()) logger.info("Identica Social is not connected to a bot: no platform in its settings is enabled");
	}

	/**
	 * Returns the platforms players can link their account to.
	 *
	 * @return those that are enabled, whether or not their bot can be reached now
	 */
	public @NotNull List<Platform> enabled() {
		return platforms.values().stream().filter(Platform::isEnabled).toList();
	}

	public @NotNull Optional<Platform> find(@NotNull String id) {
		return Optional.ofNullable(platforms.get(id));
	}

	public boolean isReachable(@NotNull String id) {
		return find(id).filter(Platform::isReachable).isPresent();
	}

	/**
	 * Returns what players read for a platform.
	 *
	 * @param id the platform's id
	 * @return its name, or the id when it is gone from the settings
	 */
	public @NotNull String nameOf(@NotNull String id) {
		return find(id).map(Platform::getName).orElse(id);
	}

	@Override
	public synchronized void close() {
		platforms.values().forEach(Platform::close);
	}

	private boolean isUsable(String id) {
		if (ID.matcher(id).matches()) return true;

		logger.severe("Identica Social leaves out the platform %s: its id may have up to 32 lower-case letters, digits and -", id);
		return false;
	}
}
