package me.whereareiam.identica.addon.social.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.Action;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * An action on an account, which only the member the account is linked to can ask for.
 */
@RequiredArgsConstructor
public final class LinkedAction implements Action {
	private final @NotNull LinkStore links;
	private final @NotNull OnLink action;

	@Override
	public @NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull String platform, @NotNull BotMessage message) {
		return find(platform, message.getAccount(), message.getUser())
				.map(link -> action.run(link, message))
				.orElseGet(ActionStatus.NOT_LINKED::result);
	}

	private @NotNull Optional<LinkEntity> find(String platform, @Nullable String account, @Nullable String user) {
		if (account == null || user == null) return Optional.empty();

		try {
			return links.find(UUID.fromString(account), new Member(platform, user));
		} catch (IllegalArgumentException noId) {
			return Optional.empty();
		}
	}

	/**
	 * What to do with the account, once it is sure that it is the member's.
	 */
	@FunctionalInterface
	public interface OnLink {
		@NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull LinkEntity link, @NotNull BotMessage message);
	}
}
