package me.whereareiam.identica.feature.verification.type.status;

/**
 * Status for an authentication or protected-action verification challenge.
 */
public enum VerificationChallengeStatus {
	WAITING,
	VERIFIED,
	/**
	 * The answer was wrong; the challenge keeps waiting for another one.
	 */
	INVALID,
	/**
	 * The answer refuses the challenge, such as a player who says the login is not theirs. The challenge is over, and
	 * the login it guards ends.
	 */
	DENIED,
	/**
	 * Too many answers were wrong, so none is taken for a while; the result says for how long.
	 */
	LIMITED,
	EXPIRED,
	METHOD_NOT_SELECTED,
	METHOD_UNAVAILABLE,
	PROVIDER_UNSUPPORTED,
	PROVIDER_VERIFICATION_DISABLED
}
