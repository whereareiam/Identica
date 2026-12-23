package me.whereareiam.identica.addon.social.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;

/**
 * Lets a member get someone else off their account.
 */
@RequiredArgsConstructor
public final class AccountControl {
	private final @NotNull LinkStore links;
	private final @NotNull OnlinePlayers players;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;
	private final @NotNull InstantSource clock;

	public @NotNull NetworkMessage.NetworkMessageBuilder kick(@NotNull LinkEntity link) {
		return players.connected(link.getUniqueId())
				.map(player -> {
					player.disconnect(messages.block().kicked(platforms.nameOf(link.getPlatform())));
					return ActionStatus.OK.result();
				})
				.orElseGet(ActionStatus.NOT_ONLINE::result);
	}

	/**
	 * Lets nobody log in to an account until its owner unblocks it. Every proxy does this at the same time, and the
	 * one the player is on disconnects them.
	 *
	 * @param link the account's link
	 * @return that it is blocked
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder block(@NotNull LinkEntity link) {
		if (link.getBlockedAt() == null) links.setBlocked(link.getUniqueId(), clock.millis());
		players.connected(link.getUniqueId()).ifPresent(player -> player.disconnect(messages.block().screen(platforms.nameOf(link.getPlatform()))));

		return ActionStatus.OK.result();
	}

	public @NotNull NetworkMessage.NetworkMessageBuilder unblock(@NotNull LinkEntity link) {
		links.setBlocked(link.getUniqueId(), null);

		return ActionStatus.OK.result();
	}
}
