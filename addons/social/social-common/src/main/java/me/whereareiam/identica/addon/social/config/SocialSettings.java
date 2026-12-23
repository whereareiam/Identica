package me.whereareiam.identica.addon.social.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Map;

/**
 * The addon's {@code settings} file.
 */
@Getter
@Setter
@NoArgsConstructor
public class SocialSettings {
	private static final int LONGEST_NETWORK_NAME = 64;

	/** Where players can link their account, by an id that links keep. */
	private @NotNull Map<String, Platform> platforms;
	private @NotNull Link link;
	private @NotNull PasswordReset passwordReset;

	private static @NotNull Duration atLeastAMinute(@NotNull Duration duration, @NotNull String name) {
		if (duration.compareTo(Duration.ofMinutes(1)) < 0) throw new IllegalStateException(name + " must be at least a minute");

		return duration;
	}

	/**
	 * A platform and how the network reaches its bot.
	 */
	@Getter
	@Setter
	@NoArgsConstructor
	public static class Platform {
		/** What players read for the platform. */
		private @NotNull String name;
		/** What people read for the network on the platform. */
		private @NotNull String networkName;
		private boolean enabled;
		/** The bot's address for this network. */
		private @NotNull String url;
		/** The id by which the bot knows the network, which nobody else reads. */
		private @NotNull String network;
		/** The key both sides hold. */
		private @NotNull String key;
		/** Lets the address be plain http on another machine, for a bot that is reached through a private network. */
		private boolean allowUnencrypted;

		/**
		 * Returns what people read for the network on the platform.
		 *
		 * @return the name the bot is told
		 * @throws IllegalArgumentException when it has more characters than the bot takes, or none
		 */
		public @NotNull String networkName() {
			if (networkName == null || networkName.isBlank() || networkName.length() > LONGEST_NETWORK_NAME)
				throw new IllegalArgumentException("networkName must have 1 to " + LONGEST_NETWORK_NAME + " characters");

			return networkName;
		}
	}

	/**
	 * Linking an account.
	 */
	@Getter
	@Setter
	@NoArgsConstructor
	public static class Link {
		/** How long a code works. */
		private @NotNull Duration codeLifetime;
		/** How many accounts one member can link. */
		private int accountsPerMember;

		/** @return how long a code works; rejects durations nobody could enter a code in */
		public @NotNull Duration lifetime() {
			return atLeastAMinute(codeLifetime, "link.codeLifetime");
		}
	}

	/**
	 * Choosing a new password with a code from the bot.
	 */
	@Getter
	@Setter
	@NoArgsConstructor
	public static class PasswordReset {
		private boolean enabled;
		/** How long a code works. */
		private @NotNull Duration codeLifetime;

		/** @return how long a code works; rejects durations nobody could enter a code in */
		public @NotNull Duration lifetime() {
			return atLeastAMinute(codeLifetime, "passwordReset.codeLifetime");
		}
	}
}
