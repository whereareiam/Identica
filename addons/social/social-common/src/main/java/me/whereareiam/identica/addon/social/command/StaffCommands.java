package me.whereareiam.identica.addon.social.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Unlinking;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Helps players who lost their account on a platform.
 */
@RequiredArgsConstructor
public final class StaffCommands {
	private final @NotNull AccountService accounts;
	private final @NotNull LinkStore links;
	private final @NotNull Unlinking unlinking;
	private final @NotNull SocialMessages messages;

	@Definition("social-admin-unlink")
	@Command("identica admin social unlink <player>")
	public void unlink(@NotNull Actor sender, @Argument("player") String player) {
		sender.send(onLink(player, link -> {
			unlinking.force(link);
			return messages.staff().unlinked(player);
		}));
	}

	@Definition("social-admin-unblock")
	@Command("identica admin social unblock <player>")
	public void unblock(@NotNull Actor sender, @Argument("player") String player) {
		sender.send(onLink(player, link -> {
			if (link.getBlockedAt() == null) return messages.staff().notBlocked(player);

			links.setBlocked(link.getUniqueId(), null);
			return messages.staff().unblocked(player);
		}));
	}

	private Message onLink(String player, Function<LinkEntity, Message> action) {
		List<Account> found = find(player);
		if (found.size() != 1) return messages.staff().unknown(player);

		return links.find(found.getFirst().getUniqueId()).map(action).orElseGet(() -> messages.staff().notLinked(player));
	}

	private List<Account> find(String player) {
		try {
			return accounts.find(UUID.fromString(player)).stream().toList();
		} catch (IllegalArgumentException name) {
			return accounts.find(player);
		}
	}
}
