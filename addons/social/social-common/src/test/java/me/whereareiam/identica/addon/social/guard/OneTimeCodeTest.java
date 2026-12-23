package me.whereareiam.identica.addon.social.guard;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("One-time codes")
class OneTimeCodeTest {
	@DisplayName("Are readable and do not repeat")
	@Test
	void areReadable() {
		Set<String> codes = new HashSet<>();
		for (int i = 0; i < 1000; i++) {
			String code = OneTimeCode.create();
			assertTrue(code.matches("[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}"), code);
			codes.add(code);
		}

		assertEquals(1000, codes.size());
	}

	@DisplayName("Have one hash however they are typed")
	@Test
	void haveOneHash() {
		String hash = OneTimeCode.hash("K7QM-4XPA");

		assertEquals(hash, OneTimeCode.hash("k7qm4xpa"));
		assertEquals(hash, OneTimeCode.hash("  K7QM 4XPA "));
		assertNotEquals(hash, OneTimeCode.hash("K7QM-4XPB"));
		assertEquals(64, OneTimeCode.hash("x".repeat(100_000)).length());
	}
}
