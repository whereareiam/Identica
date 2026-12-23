package me.whereareiam.identica.addon.social.connection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExchangeKeyTest {
	private static final JsonNode SAMPLES = samples();
	private static final ExchangeKey KEY = ExchangeKey.parse(SAMPLES.path("key").asText());

	@DisplayName("The published samples are signed and refused as the protocol says")
	@ParameterizedTest(name = "{0}")
	@MethodSource("published")
	void agreesWithThePublishedSamples(String name, JsonNode sample) {
		ExchangeKey.Direction direction = ExchangeKey.Direction.valueOf(sample.path("direction").asText().toUpperCase(Locale.ROOT));
		String network = sample.path("network").asText();
		long time = sample.path("time").asLong();
		String nonce = sample.path("nonce").asText();
		byte[] body = sample.path("body").asText().getBytes(StandardCharsets.UTF_8);
		String signature = sample.path("signature").asText();

		assertEquals(sample.path("valid").asBoolean(), KEY.verifies(signature, direction, network, time, nonce, body));
		if (sample.path("valid").asBoolean())
			assertEquals(signature, KEY.sign(direction, network, time, nonce, body));
	}

	@Test
	void refusesAShortKeyWithoutQuotingIt() {
		IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> ExchangeKey.parse("c2hvcnQ"));

		assertTrue(failure.getMessage().contains("5 bytes"));
		assertFalse(failure.getMessage().contains("c2hvcnQ"));
	}

	@Test
	void refusesAnUnreadableKeyWithoutQuotingIt() {
		IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> ExchangeKey.parse("no key! no key! no key! no key! no key!"));

		assertFalse(failure.getMessage().contains("!"));
	}

	private static Stream<Arguments> published() {
		return StreamSupport.stream(SAMPLES.path("samples").spliterator(), false)
				.map(sample -> Arguments.of(sample.path("name").asText(), sample));
	}

	private static JsonNode samples() {
		try (InputStream file = ExchangeKeyTest.class.getResourceAsStream("/exchange-samples.json")) {
			return new ObjectMapper().readTree(file);
		} catch (IOException failure) {
			throw new ExceptionInInitializerError(failure);
		}
	}
}
