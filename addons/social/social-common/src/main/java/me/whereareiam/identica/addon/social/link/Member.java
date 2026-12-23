package me.whereareiam.identica.addon.social.link;

import me.whereareiam.identica.addon.social.database.LinkEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Someone on a platform. An id is only unique on its own platform, so the two always go together.
 *
 * @param platform the platform's id in the settings
 * @param user the member's id on the platform
 */
public record Member(@NotNull String platform, @NotNull String user) {
	public static @NotNull Member of(@NotNull LinkEntity link) {
		return new Member(link.getPlatform(), link.getUserId());
	}

	/**
	 * Returns one text that names the member among those of every platform.
	 *
	 * @return the platform and the id
	 */
	public @NotNull String key() {
		return platform + ":" + user;
	}
}
