package me.whereareiam.identica.provider.credential.cryptography.sha;

import me.whereareiam.identica.provider.credential.PasswordCheck;
import org.jetbrains.annotations.NotNull;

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
 */
final class ShaPasswordCheck implements PasswordCheck {
	private static final HexFormat HEX = HexFormat.of();

	private final String id;
	private final String digest;
	private final boolean twice;

	ShaPasswordCheck(@NotNull String id, @NotNull String digest, boolean twice) {
		this.id = id;
		this.digest = digest;
		this.twice = twice;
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
		return HEX.formatHex(newDigest().digest(text.getBytes(StandardCharsets.UTF_8)));
	}

	private MessageDigest newDigest() {
		try {
			return MessageDigest.getInstance(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(digest + " is required by every Java runtime", exception);
		}
	}
}
