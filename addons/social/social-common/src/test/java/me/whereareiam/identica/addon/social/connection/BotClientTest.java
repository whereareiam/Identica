package me.whereareiam.identica.addon.social.connection;

import me.whereareiam.identica.addon.social.connection.document.ExchangeRequest;
import me.whereareiam.identica.addon.social.connection.exception.ExchangeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.InstantSource;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotClientTest {
	private FakeBot bot;

	@BeforeEach
	void startBot() throws IOException {
		bot = new FakeBot();
	}

	@AfterEach
	void stopBot() {
		bot.close();
	}

	@Test
	void takesASignedAnswer() throws Exception {
		assertEquals(1, client(bot.address(), FakeBot.KEY).send(request()).getVersion());
	}

	@Test
	void refusesAnAnswerSignedWithAnotherKey() {
		bot.key = ExchangeKey.parse("AQECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8");

		assertFails("not signed");
	}

	@Test
	void refusesTheAnswerOfAnotherRequest() {
		bot.nonce = "AAAAAAAAAAAAAAAAAAAAAA";

		assertFails("not signed");
	}

	@Test
	void refusesAnAnswerFromAnotherTime() {
		bot.clockShift = -Duration.ofMinutes(6).toMillis();

		assertFails("clocks");
	}

	@Test
	void readsNoMoreThanAnAnswerMayHave() {
		bot.padding = BotClient.MAXIMUM_BYTES;

		assertFails("too large");
	}

	@Test
	void saysWhatToCheckWhenTheBotRefusesTheSignature() {
		ExchangeException failure = assertThrows(ExchangeException.class,
				() -> client(bot.address(), ExchangeKey.parse("AQECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8")).send(request()));

		assertTrue(failure.getMessage().contains("refused the signature"));
	}

	@Test
	void saysWhenTheBotSpeaksAnotherVersion() {
		bot.status = 426;

		assertFails("another version");
	}

	@Test
	void failsWhenNothingListens() {
		URI address = bot.address();
		bot.close();

		ExchangeException failure = assertThrows(ExchangeException.class, () -> client(address, FakeBot.KEY).send(request()));
		assertTrue(failure.getMessage().contains("cannot be reached"));
	}

	private void assertFails(String reason) {
		ExchangeException failure = assertThrows(ExchangeException.class, () -> client(bot.address(), FakeBot.KEY).send(request()));

		assertTrue(failure.getMessage().contains(reason), failure.getMessage());
	}

	private static BotClient client(URI address, ExchangeKey key) {
		return new BotClient(HttpClient.newHttpClient(), address, FakeBot.NETWORK, key, InstantSource.system());
	}

	private static ExchangeRequest request() {
		return ExchangeRequest.builder().version(1).instance("proxy-1").run("run").received(List.of()).messages(List.of()).build();
	}
}
