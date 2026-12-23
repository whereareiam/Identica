package me.whereareiam.identica.addon.social.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.Action;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.LinkDocument;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.player.AccountNames;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Tells a bot every link of its platform, a page at a time, so that it can catch up after it was away.
 */
@RequiredArgsConstructor
public final class LinkListing implements Action {
	private static final int LARGEST_PAGE = 500;

	private final @NotNull LinkStore links;
	private final @NotNull AccountNames names;

	@Override
	public @NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull String platform, @NotNull BotMessage message) {
		int limit = message.getLimit() == null ? LARGEST_PAGE : Math.clamp(message.getLimit(), 1, LARGEST_PAGE);
		List<LinkEntity> page = links.page(platform, message.getAfter() == null ? "" : message.getAfter(), limit);

		return ActionStatus.OK.result()
				.links(page.stream().map(link -> new LinkDocument(link.getUserId(), names.of(link.getUniqueId()))).toList())
				.next(page.size() < limit ? null : page.getLast().getUserId());
	}
}
