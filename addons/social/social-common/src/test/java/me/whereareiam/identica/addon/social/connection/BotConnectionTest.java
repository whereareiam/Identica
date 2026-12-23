package me.whereareiam.identica.addon.social.connection;

import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.logging.LoggingHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.InstantSource;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class BotConnectionTest {
	private final BlockingQueue<BotMessage> handled = new LinkedBlockingQueue<>();
	private final Outbox outbox = new Outbox(InstantSource.system());
	private FakeBot bot;
	private BotConnection connection;

	@BeforeEach
	void connect() throws IOException {
		bot = new FakeBot();
		connection = new BotConnection(
				new BotClient(HttpClient.newHttpClient(), bot.address(), FakeBot.NETWORK, FakeBot.KEY, InstantSource.system()),
				"Discord", "Lantern Network", "proxy-1", outbox, handled::add, mock(LoggingHelper.class));
	}

	@AfterEach
	void disconnect() {
		connection.close();
		bot.close();
	}

	@Test
	void isReachableOnceTheBotAnswered() {
		assertFalse(connection.isReachable());

		connection.open();

		assertTrue(eventually(connection::isReachable));
		assertEquals("Lantern Network", bot.networkName);
	}

	@Test
	void stopsBeingReachableWhenTheBotLeavesAndComesBackWithIt() {
		connection.open();
		assertTrue(eventually(connection::isReachable));

		bot.status = 503;
		assertTrue(eventually(() -> !connection.isReachable()));

		bot.status = 200;
		assertTrue(eventually(connection::isReachable));
	}

	@Test
	void sendsWhatWaitedWhileTheBotWasAway() throws InterruptedException {
		bot.status = 503;
		connection.open();
		outbox.add(NetworkMessage.builder().type("link.created").user("42").build(), Long.MAX_VALUE);
		assertNull(bot.fromNetwork.poll(300, TimeUnit.MILLISECONDS));

		bot.status = 200;

		assertEquals("42", bot.fromNetwork.poll(10, TimeUnit.SECONDS).getUser());
	}

	@Test
	void repeatsAMessageTheBotDidNotTakeWithTheSameId() throws InterruptedException {
		bot.forgetful = true;
		connection.open();
		outbox.add(NetworkMessage.builder().type("link.created").build(), Long.MAX_VALUE);
		NetworkMessage first = bot.fromNetwork.poll(5, TimeUnit.SECONDS);

		bot.forgetful = false;

		assertEquals(first.getId(), bot.fromNetwork.poll(10, TimeUnit.SECONDS).getId());
		assertNull(bot.fromNetwork.poll(1500, TimeUnit.MILLISECONDS), "a taken message is not sent again");
	}

	@Test
	void handlesARepeatedMessageOnceAndAcknowledgesIt() throws InterruptedException {
		bot.repeating = true;
		bot.toNetwork.add(BotMessage.builder().id("a").type("account.show").build());

		connection.open();

		assertEquals("a", handled.poll(5, TimeUnit.SECONDS).getId());
		assertTrue(eventually(() -> bot.acknowledged.contains("a")));
		assertNull(handled.poll(500, TimeUnit.MILLISECONDS));
	}

	@Test
	void sendsWithoutWaitingForTheHeldRequest() throws InterruptedException {
		connection.open();
		assertTrue(eventually(connection::isReachable));

		outbox.add(NetworkMessage.builder().type("login.notice").build(), Long.MAX_VALUE);

		assertNotNull(bot.fromNetwork.poll(2, TimeUnit.SECONDS));
	}

	private static boolean eventually(BooleanSupplier condition) {
		long end = System.nanoTime() + Duration.ofSeconds(10).toNanos();
		while (System.nanoTime() < end) {
			if (condition.getAsBoolean()) return true;
			try {
				Thread.sleep(10);
			} catch (InterruptedException interrupted) {
				return false;
			}
		}

		return false;
	}
}
