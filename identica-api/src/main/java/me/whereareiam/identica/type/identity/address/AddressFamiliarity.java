package me.whereareiam.identica.type.identity.address;

/**
 * Whether an account logged in from an address before.
 */
public enum AddressFamiliarity {
	/**
	 * The account registered or logged in from the address, or from one that counts as the same.
	 */
	KNOWN,

	/**
	 * None of the account's kept addresses counts as this one.
	 */
	NEW,

	/**
	 * It cannot be told: logins are not recorded, the address is ignored or not an IP address, or the database failed.
	 */
	UNKNOWN
}
