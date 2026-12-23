package me.whereareiam.identica.addon.social.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.addon.social.link.code.CodeAnswer;
import me.whereareiam.identica.addon.social.link.code.PlatformChoice;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationSwitch;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * What players do about linking their account and confirming its logins. Every command is for a player who is logged in: someone who only joined with
 * the account's name is not answered.
 */
@RequiredArgsConstructor
public final class LinkCommands {
	private final @NotNull OnlinePlayers players;
	private final @NotNull PlatformChoice choice;
	private final @NotNull CodeAnswer answers;
	private final @NotNull ConfirmationSwitch confirmation;

	@Definition("social-link")
	@Command("link [platform]")
	public void link(@NotNull Actor sender, @Argument("platform") @Nullable String platform) {
		withAccount(sender, (player, account) -> choice.start(player, account, platform));
	}

	@Definition("social-link-confirm")
	@Command("link confirm")
	public void confirm(@NotNull Actor sender) {
		withAccount(sender, answers::confirm);
	}

	@Definition("social-link-cancel")
	@Command("link cancel")
	public void cancel(@NotNull Actor sender) {
		withAccount(sender, answers::cancel);
	}

	@Definition("social-confirmation-off")
	@Command("link confirmation off")
	public void turnConfirmationOff(@NotNull Actor sender) {
		withAccount(sender, confirmation::turnOff);
	}

	@Definition("social-confirmation-cancel")
	@Command("link confirmation cancel")
	public void keepConfirmation(@NotNull Actor sender) {
		withAccount(sender, confirmation::cancel);
	}

	private void withAccount(Actor sender, BiConsumer<Identity, UUID> action) {
		if (sender instanceof Identity player && players.isLoggedIn(player)) action.accept(player, player.getAccountUniqueId());
	}
}
