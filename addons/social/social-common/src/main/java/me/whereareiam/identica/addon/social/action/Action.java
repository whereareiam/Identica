package me.whereareiam.identica.addon.social.action;

import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import org.jetbrains.annotations.NotNull;

/**
 * Does one thing the bot asks for.
 */
@FunctionalInterface
public interface Action {
	/**
	 * Does it. May block: every message has a thread of its own.
	 *
	 * @param platform the id of the platform whose bot asks
	 * @param message what the bot asks, whose fields can be missing
	 * @return the result
	 */
	@NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull String platform, @NotNull BotMessage message);
}
