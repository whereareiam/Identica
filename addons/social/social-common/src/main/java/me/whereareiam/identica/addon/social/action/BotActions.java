package me.whereareiam.identica.addon.social.action;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.logging.LoggingHelper;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Hands what a bot asks to the {@link Action} of its type and sends the result back.
 */
@RequiredArgsConstructor
public final class BotActions implements BiConsumer<String, BotMessage> {
	private final @NotNull Map<ActionType, Action> actions;
	private final @NotNull BiConsumer<String, NetworkMessage> results;
	private final @NotNull LoggingHelper logger;

	@Override
	public void accept(@NotNull String platform, @NotNull BotMessage message) {
		ActionType type = ActionType.find(message.getType()).orElse(null);
		NetworkMessage.NetworkMessageBuilder result = run(type, platform, message);
		if (type == ActionType.LOGIN_UNDELIVERED) return;

		results.accept(platform, result.request(message.getId()).build());
	}

	private @NotNull NetworkMessage.NetworkMessageBuilder run(ActionType type, String platform, @NotNull BotMessage message) {
		Action action = type == null ? null : actions.get(type);
		if (action == null) return ActionStatus.UNKNOWN_ACTION.result();

		try {
			return action.run(platform, message);
		} catch (RuntimeException failure) {
			logger.severe("Could not do what the bot asked (%s): %s", type, failure);
			return ActionStatus.FAILED.result();
		}
	}
}
