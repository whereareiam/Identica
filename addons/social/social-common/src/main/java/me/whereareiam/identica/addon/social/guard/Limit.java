package me.whereareiam.identica.addon.social.guard;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Duration;

/**
 * What can be tried only so often, so that codes cannot be guessed and nobody is flooded.
 */
@Getter
@RequiredArgsConstructor
public enum Limit {
	/** Link codes a member enters that do not exist. */
	LINK_CODE("link-code", 5, Duration.ofMinutes(10)),
	/** Reset codes entered for an account that are wrong. */
	RESET_CODE("reset-code", 5, Duration.ofMinutes(10)),
	/** Reset codes a member asks for. */
	RESET_REQUEST("reset-request", 3, Duration.ofMinutes(60)),
	/**
	 * Logins a member is asked to confirm. Someone who knows a password could otherwise ask until the member presses
	 * the wrong button.
	 */
	LOGIN_QUESTION("login-question", 5, Duration.ofMinutes(10));

	private final String key;
	private final int amount;
	private final Duration period;
}
