package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.Action;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.guard.Limits;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.model.attempt.Attempt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.IntSupplier;

/**
 * A member enters a player's code in the bot. That links nothing yet: the player is shown the member's name in the
 * game, by the proxy they are on, and has to agree. So a code someone else reads or guesses is of no use alone.
 */
@RequiredArgsConstructor
public final class CodeRedemption implements Action {
	private static final int LONGEST_NAME = 64;

	private final @NotNull LinkCodeStore codes;
	private final @NotNull LinkStore links;
	private final @NotNull Attempts attempts;
	private final @NotNull AccountNames names;
	private final @NotNull IntSupplier accountsPerMember;

	@Override
	public @NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull String platform, @NotNull BotMessage message) {
		String user = message.getUser();
		if (user == null || user.isBlank() || message.getCode() == null) return ActionStatus.UNKNOWN_CODE.result();

		Member member = new Member(platform, user);
		if (links.of(member).size() >= accountsPerMember.getAsInt()) return ActionStatus.TOO_MANY_ACCOUNTS.result();

		Attempt attempt = attempts.take(Limits.LINK_CODE, member.key());
		if (!attempt.isAllowed()) return ActionStatus.TOO_MANY_TRIES.result();

		Optional<LinkCodeEntity> code = codes.findUnclaimed(platform, message.getCode());
		if (code.isEmpty()) return ActionStatus.UNKNOWN_CODE.result();

		attempts.giveBack(attempt);

		return claim(code.get(), user, readable(message.getUserName(), user));
	}

	private NetworkMessage.NetworkMessageBuilder claim(LinkCodeEntity code, String user, String userName) {
		if (links.find(code.getUniqueId()).isPresent()) return ActionStatus.ALREADY_LINKED.result();
		if (!codes.claim(code.getHash(), user, userName)) return ActionStatus.UNKNOWN_CODE.result();

		return ActionStatus.ASK_IN_GAME.result().account(names.of(code.getUniqueId()));
	}

	/** The name is shown to the player as it is, so nothing in it may break a line or hide the rest. */
	private static String readable(@Nullable String name, String user) {
		String printable = name == null ? "" : name.replaceAll("\\p{C}", "").strip();
		if (printable.isEmpty()) return user;

		return printable.substring(0, Math.min(printable.length(), LONGEST_NAME));
	}
}
