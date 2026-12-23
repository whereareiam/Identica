package me.whereareiam.identica.type;

/**
 * How the connection to a database server is encrypted.
 */
public enum DatabaseEncryption {
	/**
	 * Not encrypted. A server that accepts only encrypted connections refuses it.
	 */
	NONE,

	/**
	 * Encrypted, with any certificate the server shows. It keeps others from reading along, but does not prove that
	 * the server is the right one.
	 */
	UNVERIFIED,

	/**
	 * Encrypted, with a certificate that Java trusts and that is issued for the configured host.
	 */
	VERIFIED
}
