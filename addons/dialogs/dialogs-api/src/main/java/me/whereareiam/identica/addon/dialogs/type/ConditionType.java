package me.whereareiam.identica.addon.dialogs.type;

/**
 * What a condition of a dialog or of the loading screen looks at.
 */
public enum ConditionType {
	/**
	 * What the player is asked for, such as {@code credential:password}.
	 */
	PROMPT,
	/**
	 * The key of one of the texts that ask, such as {@code credential.login.invalid}.
	 */
	MESSAGE,
	/**
	 * What the player still has to do: {@code REGISTRATION}, {@code AUTHENTICATION} or {@code MIGRATION}.
	 */
	SCENARIO,
	/**
	 * The hostname the player connected through.
	 */
	HOST,
	/**
	 * The provider the player joins with. Known on the loading screen only.
	 */
	PROVIDER,
	/**
	 * The server the player intends to reach. Known on the loading screen only.
	 */
	SERVER
}
