package me.whereareiam.identica.addon.social.connection;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.replication.codec.SnapshotCodec;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What this instance still has to tell the bot. A message stays until the bot says it has it or until it is no longer
 * worth telling. It lives in memory only: whatever has to survive a restart is in the database.
 */
@RequiredArgsConstructor
public final class Outbox {
	/** Most messages one request carries. */
	static final int BATCH = 50;
	/** Most bytes the messages of one request take together, which leaves room for the rest of its body. */
	static final int BATCH_BYTES = 200 * 1024;
	/** Most messages kept. Beyond it the oldest go first, so an absent bot cannot fill the memory. */
	static final int CAPACITY = 1000;

	private final @NotNull InstantSource clock;
	private final SnapshotCodec<NetworkMessage> codec = SnapshotCodec.json(NetworkMessage.class);
	private final Map<String, Entry> entries = new LinkedHashMap<>();

	/**
	 * Adds a message and gives it its id.
	 *
	 * @param message the message, without an id
	 * @param expiresAt when it is no longer worth telling, in epoch milliseconds
	 */
	public synchronized void add(@NotNull NetworkMessage message, long expiresAt) {
		NetworkMessage identified = message.withId(UUID.randomUUID().toString());
		if (entries.size() >= CAPACITY) entries.remove(entries.keySet().iterator().next());

		entries.put(identified.getId(), new Entry(identified, codec.encode(identified).length, expiresAt));
		notifyAll();
	}

	/**
	 * Waits until there is something to tell and returns the oldest of it. The messages stay here until
	 * {@link #remove(Collection)}.
	 *
	 * @return at least one message, and no more than one request carries
	 * @throws InterruptedException when the connection is being closed
	 */
	synchronized @NotNull List<NetworkMessage> await() throws InterruptedException {
		while (true) {
			long now = clock.millis();
			entries.values().removeIf(entry -> entry.expiresAt() <= now);
			if (!entries.isEmpty()) return batch();

			wait();
		}
	}

	synchronized void remove(@NotNull Collection<String> ids) {
		ids.forEach(entries::remove);
	}

	private @NotNull List<NetworkMessage> batch() {
		List<NetworkMessage> batch = new ArrayList<>();
		int bytes = 0;
		for (Entry entry : entries.values()) {
			bytes += entry.bytes();
			if (!batch.isEmpty() && (bytes > BATCH_BYTES || batch.size() == BATCH)) break;

			batch.add(entry.message());
		}

		return batch;
	}

	private record Entry(NetworkMessage message, int bytes, long expiresAt) {
	}
}
