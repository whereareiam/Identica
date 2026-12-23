package me.whereareiam.identica.addon.social.connection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BotAddressTest {
	@ParameterizedTest
	@ValueSource(strings = {"https://bot.example/identica", "http://localhost:8080/identica", "http://127.0.0.1:8080", "http://[::1]:8080"})
	void takesAnAddressThatKeepsSecretsPrivate(String address) {
		assertEquals(address, BotAddress.parse(address, false).toString());
	}

	@ParameterizedTest
	@ValueSource(strings = {"http://bot.example/identica", "ftp://bot.example", "bot.example", "", "http://localhost.example", "https://"})
	void refusesAnyOther(String address) {
		assertThrows(IllegalArgumentException.class, () -> BotAddress.parse(address, false));
	}

	@Test
	void takesAPlainAddressWhenTheSettingsAllowIt() {
		assertEquals("yui", BotAddress.parse("http://yui:8080/identica", true).getHost());
	}
}
