package me.whereareiam.identica.addon.social.connection;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.ExchangeAnswer;
import me.whereareiam.identica.addon.social.connection.document.ExchangeRequest;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.replication.codec.SnapshotCodec;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A bot on this machine that speaks the protocol as its description says, and can be told to misbehave.
 */
public final class FakeBot implements AutoCloseable {
	public static final String NETWORK = "lantern";
	public static final String KEY_TEXT = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8";
	public static final ExchangeKey KEY = ExchangeKey.parse(KEY_TEXT);

	public final BlockingQueue<BotMessage> toNetwork = new LinkedBlockingQueue<>();
	public final BlockingQueue<NetworkMessage> fromNetwork = new LinkedBlockingQueue<>();
	/** Messages for one instance only, by the instance's name. */
	public final Map<String, BlockingQueue<BotMessage>> toInstance = new ConcurrentHashMap<>();
	/** The instances that asked this bot for messages. */
	public final Set<String> instances = ConcurrentHashMap.newKeySet();
	/** The instance each message of the network came from, by the message's id. */
	public final Map<String, String> senders = new ConcurrentHashMap<>();
	/** What the network called itself in its latest request. */
	public volatile String networkName;
	public final List<String> acknowledged = new CopyOnWriteArrayList<>();
	public volatile int status = 200;
	public volatile ExchangeKey key = KEY;
	public volatile String nonce;
	public volatile long clockShift;
	public volatile int padding;
	public volatile boolean repeating;
	public volatile boolean forgetful;

	private final SnapshotCodec<ExchangeRequest> requests = SnapshotCodec.json(ExchangeRequest.class);
	private final SnapshotCodec<ExchangeAnswer> answers = SnapshotCodec.json(ExchangeAnswer.class);
	private final HttpServer server;

	public FakeBot() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
		server.createContext("/identica", this::answer);
		server.start();
	}

	public URI address() {
		return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/identica");
	}

	@Override
	public void close() {
		server.stop(0);
	}

	private void answer(HttpExchange exchange) throws IOException {
		try (exchange) {
			byte[] body = exchange.getRequestBody().readAllBytes();
			String sentNonce = exchange.getRequestHeaders().getFirst("Identica-Nonce");
			long sentTime = Long.parseLong(exchange.getRequestHeaders().getFirst("Identica-Time"));
			boolean signed = KEY.verifies(exchange.getRequestHeaders().getFirst("Identica-Signature"),
					ExchangeKey.Direction.REQUEST, exchange.getRequestHeaders().getFirst("Identica-Network"), sentTime, sentNonce, body);
			if (!signed || status != 200) {
				exchange.sendResponseHeaders(signed ? status : 401, -1);
				return;
			}

			byte[] answer = answers.encode(answerTo(requests.decode(body)));
			byte[] padded = new byte[answer.length + padding];
			Arrays.fill(padded, (byte) ' ');
			System.arraycopy(answer, 0, padded, 0, answer.length);

			long time = System.currentTimeMillis() + clockShift;
			String answeredNonce = nonce != null ? nonce : sentNonce;
			exchange.getResponseHeaders().set("Identica-Network", NETWORK);
			exchange.getResponseHeaders().set("Identica-Time", Long.toString(time));
			exchange.getResponseHeaders().set("Identica-Nonce", answeredNonce);
			exchange.getResponseHeaders().set("Identica-Signature", key.sign(ExchangeKey.Direction.ANSWER, NETWORK, time, answeredNonce, padded));
			exchange.sendResponseHeaders(200, padded.length);
			exchange.getResponseBody().write(padded);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		}
	}

	private ExchangeAnswer answerTo(ExchangeRequest request) throws InterruptedException {
		networkName = request.getNetworkName();
		acknowledged.addAll(request.getReceived());
		List<String> taken = forgetful ? List.of() : request.getMessages().stream().map(NetworkMessage::getId).toList();
		request.getMessages().forEach(message -> senders.put(message.getId(), request.getInstance()));
		fromNetwork.addAll(request.getMessages());
		instances.add(request.getInstance());

		// Holds a request much shorter than a real bot, so a test never waits for it.
		BotMessage message = request.getWait() == 0 ? null : next(request.getInstance());
		if (message != null && repeating && !acknowledged.contains(message.getId())) toNetwork.add(message);

		return ExchangeAnswer.builder().version(1).received(taken).messages(message == null ? List.of() : List.of(message)).build();
	}

	private BotMessage next(String instance) throws InterruptedException {
		BotMessage own = toInstance.computeIfAbsent(instance, name -> new LinkedBlockingQueue<>()).poll();
		return own != null ? own : toNetwork.poll(200, TimeUnit.MILLISECONDS);
	}
}
