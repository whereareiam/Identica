package me.whereareiam.identica.addon.social.connection;

import org.jetbrains.annotations.NotNull;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * The key a network and its bot share, which signs what each sends the other. The key itself is never sent, and
 * neither it nor a signature is part of a message or a log line.
 */
public final class ExchangeKey {
	/** Fewest bytes a key may have, so it cannot be guessed. */
	public static final int MINIMUM_BYTES = 32;

	private static final String ALGORITHM = "HmacSHA256";
	private static final String PREFIX = "v1=";

	private final SecretKeySpec key;

	private ExchangeKey(byte[] bytes) {
		this.key = new SecretKeySpec(bytes, ALGORITHM);
	}

	/**
	 * Reads a key as the settings hold it.
	 *
	 * @param text the key in base64url, without padding
	 * @return the key
	 * @throws IllegalArgumentException when the text is not base64url or the key is shorter than {@link #MINIMUM_BYTES}
	 */
	public static @NotNull ExchangeKey parse(@NotNull String text) {
		byte[] bytes;
		try {
			bytes = Base64.getUrlDecoder().decode(text.strip());
		} catch (IllegalArgumentException failure) {
			// The original message quotes characters of the key.
			throw new IllegalArgumentException("The key is not written in base64url");
		}
		if (bytes.length < MINIMUM_BYTES)
			throw new IllegalArgumentException("The key has " + bytes.length + " bytes, it needs at least " + MINIMUM_BYTES);

		return new ExchangeKey(bytes);
	}

	/**
	 * Signs a body.
	 *
	 * @param direction whether the body is a request or an answer
	 * @param network the network's id at the bot
	 * @param time when it is sent, in epoch milliseconds
	 * @param nonce the request's nonce, which its answer repeats
	 * @param body the body, exactly as it is sent
	 * @return the signature, as its header carries it
	 */
	public @NotNull String sign(@NotNull Direction direction, @NotNull String network, long time, @NotNull String nonce, byte @NotNull [] body) {
		String head = String.join("\n", "v1", direction.text, network, Long.toString(time), nonce, "");
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(key);
			mac.update(head.getBytes(StandardCharsets.UTF_8));

			return PREFIX + HexFormat.of().formatHex(mac.doFinal(body));
		} catch (GeneralSecurityException failure) {
			throw new IllegalStateException("This Java has no " + ALGORITHM, failure);
		}
	}

	/**
	 * Tells whether a signature fits a body. The comparison takes the same time wherever the two differ.
	 *
	 * @param signature the signature that came with the body
	 * @return whether the holder of the key signed exactly this
	 */
	public boolean verifies(@NotNull String signature, @NotNull Direction direction, @NotNull String network, long time, @NotNull String nonce, byte @NotNull [] body) {
		byte[] expected = sign(direction, network, time, nonce, body).getBytes(StandardCharsets.UTF_8);

		return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * Which way a body goes. It is signed too, so a request can never be passed off as an answer.
	 */
	public enum Direction {
		REQUEST("request"),
		ANSWER("answer");

		private final String text;

		Direction(String text) {
			this.text = text;
		}
	}
}
