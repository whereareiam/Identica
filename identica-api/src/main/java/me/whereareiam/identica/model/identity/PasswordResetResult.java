package me.whereareiam.identica.model.identity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Outcome of replacing an account's password.
 */
@Getter
@ToString
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PasswordResetResult {
	private final @NotNull Status status;
	/**
	 * Which of the provider's password rules the new password breaks, in the provider's words, set when the status is
	 * {@link Status#REFUSED}.
	 */
	private final @Nullable Message message;

	/**
	 * The password was replaced.
	 *
	 * @return the result
	 */
	public static @NotNull PasswordResetResult changed() {
		return new PasswordResetResult(Status.CHANGED, null);
	}

	/**
	 * The new password breaks a password rule; the old one still applies.
	 *
	 * @param message the broken rule, in the provider's words
	 * @return the result
	 */
	public static @NotNull PasswordResetResult refused(@NotNull Message message) {
		return new PasswordResetResult(Status.REFUSED, message);
	}

	/**
	 * The account has no password to replace.
	 *
	 * @return the result
	 */
	public static @NotNull PasswordResetResult noPassword() {
		return new PasswordResetResult(Status.NO_PASSWORD, null);
	}

	/**
	 * The provider could not store the password; the old one still applies.
	 *
	 * @return the result
	 */
	public static @NotNull PasswordResetResult failed() {
		return new PasswordResetResult(Status.FAILED, null);
	}

	/**
	 * What became of the password.
	 */
	public enum Status {
		CHANGED,
		REFUSED,
		NO_PASSWORD,
		FAILED
	}
}
