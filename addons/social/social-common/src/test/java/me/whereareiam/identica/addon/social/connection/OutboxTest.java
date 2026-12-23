package me.whereareiam.identica.addon.social.connection;

import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OutboxTest {
	private long now = 1000;
	private final Outbox outbox = new Outbox(() -> Instant.ofEpochMilli(now));

	@Test
	void forgetsWhatIsNoLongerWorthTelling() throws InterruptedException {
		outbox.add(message("old"), 2000);
		outbox.add(message("lasting"), 9000);

		now = 2000;

		assertEquals(List.of("lasting"), types());
	}

	@Test
	void keepsWhatWasNotTaken() throws InterruptedException {
		outbox.add(message("first"), 9000);
		outbox.add(message("second"), 9000);

		outbox.remove(List.of(outbox.await().getFirst().getId()));

		assertEquals(List.of("second"), types());
	}

	@Test
	void splitsWhatOneRequestCannotCarry() throws InterruptedException {
		for (int i = 0; i < Outbox.BATCH + 1; i++) outbox.add(message("small"), 9000);
		assertEquals(Outbox.BATCH, outbox.await().size());

		outbox.remove(outbox.await().stream().map(NetworkMessage::getId).toList());
		outbox.add(message("x".repeat(Outbox.BATCH_BYTES)), 9000);

		assertEquals(List.of("small"), types());
	}

	@Test
	void dropsTheOldestWhenTheBotStaysAway() throws InterruptedException {
		outbox.add(message("oldest"), 9000);
		for (int i = 0; i < Outbox.CAPACITY; i++) outbox.add(message("newer"), 9000);

		assertEquals("newer", outbox.await().getFirst().getType());
	}

	private List<String> types() throws InterruptedException {
		return outbox.await().stream().map(NetworkMessage::getType).toList();
	}

	private static NetworkMessage message(String type) {
		return NetworkMessage.builder().type(type).build();
	}
}
