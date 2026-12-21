package me.whereareiam.identica.provider.credential.cryptography.sha;

import me.whereareiam.identica.provider.credential.PasswordCheck;
import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Checks salted SHA-2 hashes that other authentication plugins made, such as AuthMe's default
 * {@code SHA256}. It never makes hashes: a player who logs in with one is moved to the configured
 * algorithm by autoupgrade.
 *
 * <p>A hash is stored as {@code <salt>$<hex digest>}; the salt may be empty. Hashed once, the digest
 * is {@code sha(password + salt)}; hashed twice, it is {@code sha(hex(sha(password)) + salt)}, with
 * the inner digest in lowercase hex. Text is read as UTF-8.
 *
 * <p>Hex is written in full, or {@link Hex#TRIMMED} as LibreLogin writes it: without leading zeros, but at
 * least 64 digits long, for the inner digest and the stored one alike.
 */
final class ShaPasswordCheck implements PasswordCheck {
	private static final HexFormat HEX = HexFormat.of();

	private final String id;
	private final String digest;
	private final boolean twice;
	private final Hex hex;

	ShaPasswordCheck(@NotNull String id, @NotNull String digest, boolean twice, @NotNull Hex hex) {
		this.id = id;
		this.digest = digest;
		this.twice = twice;
		this.hex = hex;
	}

	@Override
	public @NotNull String id() {
		return id;
	}

	@Override
	public boolean verify(@NotNull String password, @NotNull String hash) {
		int separator = hash.lastIndexOf('$');
		if (separator < 0) return false;

		String salt = hash.substring(0, separator);
		String expected = hash.substring(separator + 1).toLowerCase(Locale.ROOT);
		String input = twice ? hex(password) + salt : password + salt;

		return MessageDigest.isEqual(
				hex(input).getBytes(StandardCharsets.US_ASCII),
				expected.getBytes(StandardCharsets.US_ASCII)
		);
	}

	private String hex(String text) {
		byte[] bytes = newDigest().digest(text.getBytes(StandardCharsets.UTF_8));

		return switch (hex) {
			case FULL -> HEX.formatHex(bytes);
			case TRIMMED -> String.format("%064x", new BigInteger(1, bytes));
		};
	}

	private MessageDigest newDigest() {
		try {
			return MessageDigest.getInstance(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(digest + " is required by every Java runtime", exception);
		}
	}

	/**
	 * How a digest is written in hex.
	 */
	enum Hex {
		/** Every byte as two digits. */
		FULL,
		/** Without leading zeros, but at least 64 digits long. */
		TRIMMED
	}
}
