package me.whereareiam.identica.addon.social.connection.platform;

import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.FakeBot;
import me.whereareiam.identica.logging.LoggingHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@DisplayName("The connection an administrator sets up")
class PlatformTest {
	private final LoggingHelper logger = mock(LoggingHelper.class);
	private final Platform platform = new Platform("discord", () -> "proxy-1", InstantSource.system(), logger);

	@AfterEach
	void close() {
		platform.close();
	}

	@DisplayName("Stays closed with settings that cannot work, and the log never repeats the key")
	@ParameterizedTest
	@CsvSource({
			"https://bot.example.com/identica, lantern, too-short-a-key",
			"https://bot.example.com/identica, lantern, ''",
			"not an address, lantern, AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8",
			"http://bot.example.com/identica, lantern, AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8",
			"https://bot.example.com/identica, Not A Name, AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8"
	})
	void refusesUnusableSettings(String url, String network, String key) {
		platform.connect(settings(url, network, key), message -> {
		});

		ArgumentCaptor<Object> reason = ArgumentCaptor.forClass(Object.class);
		verify(logger).severe(anyString(), any(), any(), reason.capture());
		assertFalse(platform.isReachable());
		if (!key.isEmpty()) assertFalse(String.valueOf(reason.getValue()).contains(key));
	}

	@DisplayName("Stays closed without a name for the network that fits, and the log says so")
	@ParameterizedTest
	@ValueSource(ints = {0, 65})
	void refusesTheNetworksName(int length) {
		SocialSettings.Platform settings = settings("https://bot.example.com/identica", FakeBot.NETWORK, FakeBot.KEY_TEXT);
		settings.setNetworkName("x".repeat(length));
		platform.connect(settings, message -> {
		});

		assertFalse(platform.isReachable());
		verify(logger).severe(anyString(), any(), any(), eq("networkName must have 1 to 64 characters"));
	}

	@DisplayName("Is only opened when it is enabled")
	@Test
	void staysClosed() throws IOException {
		try (FakeBot bot = new FakeBot()) {
			SocialSettings.Platform settings = settings(bot.address().toString(), FakeBot.NETWORK, FakeBot.KEY_TEXT);
			settings.setEnabled(false);
			platform.connect(settings, message -> {
			});

			assertFalse(platform.isReachable());
			verify(logger, never()).severe(anyString(), any(Object[].class));
		}
	}

	@DisplayName("Takes new settings while it is open")
	@Test
	void connectsAgain() throws IOException, InterruptedException {
		try (FakeBot first = new FakeBot(); FakeBot second = new FakeBot()) {
			platform.connect(settings(first.address().toString(), FakeBot.NETWORK, FakeBot.KEY_TEXT), message -> {
			});
			assertTrue(reachable());

			platform.connect(settings(second.address().toString(), FakeBot.NETWORK, FakeBot.KEY_TEXT), message -> {
			});
			assertTrue(reachable());

			platform.close();
			assertFalse(platform.isReachable());
		}
	}

	private boolean reachable() throws InterruptedException {
		Instant end = Instant.now().plus(Duration.ofSeconds(20));
		while (Instant.now().isBefore(end)) {
			if (platform.isReachable()) return true;
			Thread.sleep(20);
		}

		return false;
	}

	private static SocialSettings.Platform settings(String url, String network, String key) {
		SocialSettings.Platform settings = new SocialSettings.Platform();
		settings.setEnabled(true);
		settings.setUrl(url);
		settings.setNetworkName("Lantern Network");
		settings.setNetwork(network);
		settings.setKey(key);

		return settings;
	}
}
