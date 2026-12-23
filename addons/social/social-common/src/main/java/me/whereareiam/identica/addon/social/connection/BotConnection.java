package me.whereareiam.identica.addon.social.connection;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.ExchangeAnswer;
import me.whereareiam.identica.addon.social.connection.document.ExchangeRequest;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.exception.ExchangeException;
import me.whereareiam.identica.logging.LoggingHelper;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Keeps this instance connected to the bot. One thread holds a request open, over which the bot's messages arrive. A
 * second one sends what the {@link Outbox} has, so nothing waits for the held request to end.
 */
@RequiredArgsConstructor
public final class BotConnection implements AutoCloseable {
	/** Seconds the bot may hold a request it has nothing to answer with. */
	static final int HOLD_SECONDS = 25;
	/** How many handled messages are remembered, to handle one the bot repeats only once. */
	private static final int REMEMBERED = 2000;

	private final @NotNull BotClient client;
	/** What the log calls the bot's platform. */
	private final @NotNull String platform;
	private final @NotNull String networkName;
	private final @NotNull String instance;
	private final @NotNull Outbox outbox;
	private final @NotNull Consumer<BotMessage> handler;
	private final @NotNull LoggingHelper logger;

	private final String run = UUID.randomUUID().toString();
	private final List<Thread> threads = new ArrayList<>();
	private final Map<String, Boolean> handled = new LinkedHashMap<>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
			return size() > REMEMBERED;
		}
	};
	private volatile boolean reachable;
	private volatile boolean closed;

	/**
	 * Starts connecting. Returns at once; the bot need not be there yet.
	 */
	public synchronized void open() {
		if (closed || !threads.isEmpty()) return;

		threads.add(Thread.ofVirtual().name("identica-social-receive").start(this::receive));
		threads.add(Thread.ofVirtual().name("identica-social-send").start(this::send));
	}

	/**
	 * Tells whether the bot answered the last request that was held open.
	 *
	 * @return whether the bot can be asked something now
	 */
	public boolean isReachable() {
		return reachable;
	}

	@Override
	public synchronized void close() {
		closed = true;
		reachable = false;
		threads.forEach(Thread::interrupt);
	}

	private void receive() {
		RetryDelay delay = new RetryDelay();
		List<String> received = List.of();
		boolean warned = false;

		while (!closed) {
			try {
				// The first request after a failure comes back at once, so the bot counts as reachable without delay.
				ExchangeAnswer answer = client.send(request(reachable ? HOLD_SECONDS : 0, received, List.of()));
				if (!reachable) logger.info("Connected to the bot of %s", platform);

				reachable = !closed;
				warned = false;
				delay.reset();
				received = handle(answer);
			} catch (ExchangeException failure) {
				if (!warned && !closed) logger.warn("No connection to the bot of %s: %s. Trying again until it answers", platform, failure.getMessage());

				reachable = false;
				warned = true;
				if (!pause(delay)) return;
			} catch (InterruptedException interrupted) {
				return;
			}
		}
	}

	private void send() {
		RetryDelay delay = new RetryDelay();

		while (!closed) {
			try {
				if (deliver(outbox.await())) delay.reset();
				else if (!pause(delay)) return;
			} catch (InterruptedException interrupted) {
				return;
			}
		}
	}

	/**
	 * Tells whether the bot took at least one of the messages; asking again at once would be no use otherwise.
	 */
	private boolean deliver(@NotNull List<NetworkMessage> messages) throws InterruptedException {
		try {
			List<String> taken = client.send(request(0, List.of(), messages)).getReceived();
			if (taken == null || taken.isEmpty()) return false;

			outbox.remove(taken);
			return true;
		} catch (ExchangeException failure) {
			logger.debug("Could not send %s messages to the bot of %s: %s", messages.size(), platform, failure.getMessage());
			return false;
		}
	}

	private @NotNull ExchangeRequest request(int wait, @NotNull List<String> received, @NotNull List<NetworkMessage> messages) {
		return ExchangeRequest.builder()
				.version(BotClient.VERSION)
				.networkName(networkName)
				.instance(instance)
				.run(run)
				.wait(wait)
				.received(received)
				.messages(messages)
				.build();
	}

	private @NotNull List<String> handle(@NotNull ExchangeAnswer answer) {
		if (answer.getMessages() == null) return List.of();

		List<String> received = new ArrayList<>();
		for (BotMessage message : answer.getMessages()) {
			if (message == null || message.getId() == null) continue;

			received.add(message.getId());
			if (handled.putIfAbsent(message.getId(), Boolean.TRUE) == null)
				Thread.ofVirtual().name("identica-social-action").start(() -> handler.accept(message));
		}

		return received;
	}

	private static boolean pause(@NotNull RetryDelay delay) {
		try {
			Thread.sleep(delay.next());
			return true;
		} catch (InterruptedException interrupted) {
			return false;
		}
	}
}
