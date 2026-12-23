package me.whereareiam.identica.addon.social.connection;

import me.whereareiam.identica.addon.social.connection.document.ExchangeAnswer;
import me.whereareiam.identica.addon.social.connection.document.ExchangeRequest;
import me.whereareiam.identica.addon.social.connection.exception.ExchangeException;
import me.whereareiam.identica.replication.codec.SnapshotCodec;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.InstantSource;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Sends one signed request to the bot and reads its signed answer. An answer counts only when it is signed with the
 * network's key for exactly this request, so nobody between the two can write or replay one.
 */
public final class BotClient {
	/** Version of the protocol this side speaks. */
	public static final int VERSION = 1;
	/** Largest body either side takes. */
	static final int MAXIMUM_BYTES = 256 * 1024;

	private static final String NETWORK = "Identica-Network";
	private static final String TIME = "Identica-Time";
	private static final String NONCE = "Identica-Nonce";
	private static final String SIGNATURE = "Identica-Signature";
	private static final long CLOCK_TOLERANCE = Duration.ofMinutes(5).toMillis();
	/** How much longer than the bot may hold a request its answer may take. */
	private static final Duration ANSWER_TIME = Duration.ofSeconds(15);
	private static final Pattern NETWORK_ID = Pattern.compile("[a-z0-9-]{1,32}");
	private static final int NONCE_BYTES = 16;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final @NotNull HttpClient http;
	private final @NotNull URI address;
	private final @NotNull String network;
	private final @NotNull ExchangeKey key;
	private final @NotNull InstantSource clock;
	private final SnapshotCodec<ExchangeRequest> requests = SnapshotCodec.json(ExchangeRequest.class);
	private final SnapshotCodec<ExchangeAnswer> answers = SnapshotCodec.json(ExchangeAnswer.class);

	/**
	 * Creates the client of one network. Nothing is sent yet.
	 *
	 * @param http what carries the requests
	 * @param address the bot's address
	 * @param network the network's id at the bot
	 * @param key the key the network shares with the bot
	 * @param clock the current time
	 * @throws IllegalArgumentException when the id is none a bot can know
	 */
	public BotClient(
			@NotNull HttpClient http,
			@NotNull URI address,
			@NotNull String network,
			@NotNull ExchangeKey key,
			@NotNull InstantSource clock
	) {
		if (!NETWORK_ID.matcher(network).matches())
			throw new IllegalArgumentException("network has to be 1 to 32 lower-case letters, digits and -");

		this.http = http;
		this.address = address;
		this.network = network;
		this.key = key;
		this.clock = clock;
	}

	/**
	 * Sends a request and waits for its answer.
	 *
	 * @param request the request
	 * @return the bot's answer
	 * @throws ExchangeException when no valid answer came
	 * @throws InterruptedException when the connection is being closed
	 */
	public @NotNull ExchangeAnswer send(@NotNull ExchangeRequest request) throws ExchangeException, InterruptedException {
		byte[] body = requests.encode(request);
		long time = clock.millis();
		String nonce = nonce();
		HttpRequest sent = HttpRequest.newBuilder(address)
				.timeout(ANSWER_TIME.plusSeconds(request.getWait()))
				.header("Content-Type", "application/json")
				.header(NETWORK, network)
				.header(TIME, Long.toString(time))
				.header(NONCE, nonce)
				.header(SIGNATURE, key.sign(ExchangeKey.Direction.REQUEST, network, time, nonce, body))
				.POST(HttpRequest.BodyPublishers.ofByteArray(body))
				.build();

		try {
			HttpResponse<InputStream> response = http.send(sent, HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream content = response.body()) {
				if (response.statusCode() != 200) throw new ExchangeException(refusal(response.statusCode()));

				byte[] answer = content.readNBytes(MAXIMUM_BYTES + 1);
				if (answer.length > MAXIMUM_BYTES) throw new ExchangeException("the answer is too large");
				verify(response, nonce, answer);

				return read(answer);
			}
		} catch (IOException failure) {
			throw new ExchangeException("it cannot be reached (" + failure.getClass().getSimpleName() + ")", failure);
		}
	}

	private void verify(@NotNull HttpResponse<?> response, @NotNull String nonce, byte @NotNull [] body) throws ExchangeException {
		long time = response.headers().firstValueAsLong(TIME).orElse(0L);
		String signature = response.headers().firstValue(SIGNATURE).orElse("");
		boolean answersThis = nonce.equals(response.headers().firstValue(NONCE).orElse(""))
				&& network.equals(response.headers().firstValue(NETWORK).orElse(""));

		if (!answersThis || !key.verifies(signature, ExchangeKey.Direction.ANSWER, network, time, nonce, body))
			throw new ExchangeException("the answer is not signed with this network's key");
		if (Math.abs(clock.millis() - time) > CLOCK_TOLERANCE)
			throw new ExchangeException("the clocks of the two machines are more than 5 minutes apart");
	}

	private @NotNull ExchangeAnswer read(byte @NotNull [] body) throws ExchangeException {
		try {
			ExchangeAnswer answer = answers.decode(body);
			if (answer != null) return answer;
		} catch (RuntimeException failure) {
			throw new ExchangeException("the answer cannot be read", failure);
		}

		throw new ExchangeException("the answer is empty");
	}

	private static @NotNull String refusal(int status) {
		return switch (status) {
			case 401 -> "it refused the signature; check the network's id, the key and both clocks";
			case 426 -> "it speaks another version of the protocol; update the bot or this addon";
			default -> "it answered with status " + status;
		};
	}

	private static @NotNull String nonce() {
		byte[] bytes = new byte[NONCE_BYTES];
		RANDOM.nextBytes(bytes);

		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
