package me.whereareiam.identica.addon.social.connection;

import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Set;

/**
 * Where the bot listens. Reset codes and players' addresses travel there, so it has to be reached over HTTPS, unless
 * it runs on the same machine or the settings say the way to it is private.
 */
public final class BotAddress {
	private static final Set<String> SAME_MACHINE = Set.of("localhost", "127.0.0.1", "[::1]");

	private BotAddress() {
		throw new UnsupportedOperationException("This class cannot be instantiated");
	}

	/**
	 * Reads the bot's address as the settings hold it.
	 *
	 * @param text the address
	 * @param plainAllowed whether an address on another machine may go without HTTPS
	 * @return the address
	 * @throws IllegalArgumentException when it is no address, or one that would send secrets in the open
	 */
	public static @NotNull URI parse(@NotNull String text, boolean plainAllowed) {
		URI address = URI.create(text.strip());
		if (address.getHost() == null) throw new IllegalArgumentException("The address names no host");

		if ("https".equalsIgnoreCase(address.getScheme())) return address;
		if (!"http".equalsIgnoreCase(address.getScheme()))
			throw new IllegalArgumentException("The address has to start with https://");
		if (!plainAllowed && !SAME_MACHINE.contains(address.getHost()))
			throw new IllegalArgumentException("The address starts with http://, which is only allowed for a bot on the same machine");

		return address;
	}
}
