package me.whereareiam.identica.addon.social.guard;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Codes people type from one place into another, such as {@code K7QM-4XPA}. They have no characters that look alike,
 * and are read however they are typed: in lower case, without the dash or with spaces.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OneTimeCode {
	private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final int LENGTH = 8;
	private static final int LONGEST_TYPED = 32;
	private static final SecureRandom RANDOM = new SecureRandom();

	/**
	 * Makes a new code.
	 *
	 * @return the code, as people read it
	 */
	public static @NotNull String create() {
		StringBuilder code = new StringBuilder(LENGTH + 1);
		for (int i = 0; i < LENGTH; i++) {
			if (i == LENGTH / 2) code.append('-');
			code.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
		}

		return code.toString();
	}

	/**
	 * Returns what the database keeps of a code, so that reading the database gives nobody a code.
	 *
	 * @param typed the code, as someone typed it
	 * @return the code's hash
	 */
	public static @NotNull String hash(@NotNull String typed) {
		String shortened = typed.substring(0, Math.min(typed.length(), LONGEST_TYPED));
		String code = shortened.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("This Java has no SHA-256", failure);
		}
	}
}
