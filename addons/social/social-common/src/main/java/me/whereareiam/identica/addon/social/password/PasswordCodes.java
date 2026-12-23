package me.whereareiam.identica.addon.social.password;

import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.PasswordResetEntity;
import me.whereareiam.identica.addon.social.database.PasswordResetEntityColumns;
import me.whereareiam.identica.addon.social.guard.Attempts;
import me.whereareiam.identica.addon.social.guard.Limit;
import me.whereareiam.identica.addon.social.guard.OneTimeCode;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import me.whereareiam.identica.identity.account.AccountPasswords;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The codes with which a member chooses a new password in the game.
 */
@RequiredArgsConstructor
public final class PasswordCodes {
	private final @NotNull EntityAccess<PasswordResetEntity> resets;
	private final @NotNull AccountPasswords passwords;
	private final @NotNull ConfirmationState confirmation;
	private final @NotNull Attempts attempts;
	private final @NotNull Supplier<SocialSettings.PasswordReset> settings;
	private final @NotNull InstantSource clock;

	/**
	 * Tells whether a member can choose a new password for an account.
	 *
	 * @param account the account
	 * @return whether the network allows it and the account logs in with a password
	 */
	public boolean isAvailable(@NotNull UUID account) {
		return settings.get().isEnabled() && passwords.exists(account);
	}

	/**
	 * Gives the member a code, in place of any earlier one.
	 *
	 * @param link the account's link
	 * @return the code
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder issue(@NotNull LinkEntity link) {
		if (!isAvailable(link.getUniqueId())) return ActionStatus.NOT_AVAILABLE.result();
		if (attempts.isExhausted(Limit.RESET_REQUEST, Member.of(link).key())) return ActionStatus.TOO_MANY_TRIES.result();

		attempts.count(Limit.RESET_REQUEST, Member.of(link).key());
		String code = OneTimeCode.create();
		long expiresAt = clock.millis() + settings.get().lifetime().toMillis();
		resets.upsert(new PasswordResetEntity(link.getUniqueId(), OneTimeCode.hash(code), expiresAt, false));

		return ActionStatus.OK.result()
				.code(code)
				.expiresAt(expiresAt)
				.needsRecoveryCode(confirmation.isOn(link.getUniqueId()));
	}

	/**
	 * Finds the reset a code belongs to.
	 *
	 * @param account the account the code is entered for
	 * @param code the code, as it was typed
	 * @return the reset, or empty when the code is wrong or expired
	 */
	@NotNull Optional<PasswordResetEntity> find(@NotNull UUID account, @NotNull String code) {
		return resets.query(PasswordResetEntityColumns.UNIQUE_ID.is(account)
				.and(PasswordResetEntityColumns.HASH.is(OneTimeCode.hash(code)))
				.and(PasswordResetEntityColumns.EXPIRES_AT.above(clock.millis()))).first();
	}

	void recovered(@NotNull PasswordResetEntity reset) {
		resets.update(PasswordResetEntityColumns.UNIQUE_ID.is(reset.getUniqueId()).and(PasswordResetEntityColumns.HASH.is(reset.getHash())))
				.set(PasswordResetEntityColumns.RECOVERED, true)
				.execute();
	}

	void close(@NotNull UUID account) {
		resets.delete(account);
	}
}
