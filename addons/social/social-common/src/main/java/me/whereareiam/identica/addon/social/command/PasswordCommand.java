package me.whereareiam.identica.addon.social.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.addon.social.password.PasswordReset;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.annotation.AvailableWhilePending;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.identity.Account;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Chooses a new password with a code from their linked platform, for a player who cannot log in.
 */
@RequiredArgsConstructor
public final class PasswordCommand {
	private final @NotNull PasswordReset passwords;
	private final @NotNull AccountService accounts;
	private final @NotNull SocialMessages messages;

	@Definition("social-reset-password")
	@Command("resetpassword <code> <password> [recovery]")
	@AvailableWhilePending
	public void reset(
			@NotNull Actor sender,
			@Argument("code") String code,
			@Argument("password") String password,
			@Argument("recovery") @Nullable String recoveryCode
	) {
		if (!(sender instanceof Identity player)) return;

		UUID account = account(player);
		player.send(account == null
				? messages.password().invalidCode()
				: passwords.reset(player, account, code, password, recoveryCode));
	}

	/** Before the login ends, the connection may only have a name. */
	private @Nullable UUID account(Identity player) {
		if (player.getAccountUniqueId() != null) return player.getAccountUniqueId();

		List<Account> named = accounts.find(player.getConnectionUsername());
		return named.size() == 1 ? named.getFirst().getUniqueId() : null;
	}
}
