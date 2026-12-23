package me.whereareiam.identica.addon.social.password;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.database.PasswordResetEntity;
import me.whereareiam.identica.addon.social.guard.Limits;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.identity.account.AccountPasswords;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.attempt.Attempt;
import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Replaces a password for whoever has the code from the linked platform. While logins are confirmed there, a recovery
 * code is needed too: otherwise a stolen account on the platform would be enough to take the whole account.
 */
@RequiredArgsConstructor
public final class PasswordReset {
	private final @NotNull PasswordCodes codes;
	private final @NotNull AccountPasswords passwords;
	private final @NotNull ConfirmationState confirmation;
	private final @NotNull VerificationRecoveryCodes recoveryCodes;
	private final @NotNull Attempts attempts;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons commands;

	/**
	 * Replaces the password.
	 *
	 * @param player the player, who need not be logged in
	 * @param account the account they joined as
	 * @param code the code from the linked platform
	 * @param password the new password
	 * @param recoveryCode a recovery code, when one is needed
	 * @return what to tell the player
	 */
	public @NotNull Message reset(
			@NotNull Identity player,
			@NotNull UUID account,
			@NotNull String code,
			@NotNull String password,
			@Nullable String recoveryCode
	) {
		// Counted by address: counted by account, anyone could keep its owner from resetting by joining with its name.
		String who = player.getIp() != null ? player.getIp() : account.toString();
		Attempt attempt = attempts.take(Limits.RESET_CODE, who);
		if (!attempt.isAllowed()) return messages.password().tooManyTries();

		PasswordResetEntity reset = codes.find(account, code).orElse(null);
		if (reset == null) return messages.password().invalidCode();

		boolean needsRecoveryCode = !reset.isRecovered() && confirmation.isOn(account);
		if (needsRecoveryCode && recoveryCode != null && !recoveryCodes.redeem(account, LinkedMethod.ID, recoveryCode))
			return messages.password().invalidRecoveryCode();

		// Only wrong codes count.
		attempts.giveBack(attempt);
		if (needsRecoveryCode && recoveryCode == null) return messages.password().recoveryCodeRequired(commands.line("social-reset-password"));
		if (needsRecoveryCode) codes.recovered(reset);

		return replace(account, password);
	}

	private Message replace(UUID account, String password) {
		PasswordResetResult result = passwords.reset(account, password);

		return switch (result.getStatus()) {
			case CHANGED -> {
				codes.close(account);
				yield messages.password().changed();
			}
			case REFUSED -> result.getMessage() != null ? result.getMessage() : messages.failed();
			case NO_PASSWORD, FAILED -> messages.failed();
		};
	}
}
