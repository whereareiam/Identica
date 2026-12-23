package me.whereareiam.identica.addon.social.guard;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.model.attempt.AttemptLimit;

import java.time.Duration;

/**
 * What can be tried only so often, so that codes cannot be guessed and nobody is flooded.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Limits {
	/** Link codes a member enters that do not exist. */
	public static final AttemptLimit LINK_CODE = AttemptLimit.of("social-link-code", 5, Duration.ofMinutes(10));
	/** Reset codes entered for an account that are wrong. */
	public static final AttemptLimit RESET_CODE = AttemptLimit.of("social-reset-code", 5, Duration.ofMinutes(10));
	/** Reset codes a member asks for. */
	public static final AttemptLimit RESET_REQUEST = AttemptLimit.of("social-reset-request", 3, Duration.ofMinutes(60));
	/**
	 * Logins a member is asked to confirm. Someone who knows a password could otherwise ask until the member presses
	 * the wrong button.
	 */
	public static final AttemptLimit LOGIN_QUESTION = AttemptLimit.of("social-login-question", 5, Duration.ofMinutes(10));
}
