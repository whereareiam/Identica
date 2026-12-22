package me.whereareiam.identica.common.config.migration.text.convert;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("ICU Text")
class IcuTextTest {
	@DisplayName("Leaves words without braces as they are")
	@Test
	void leavesPlainWords() {
		assertEquals("<red>You don't</red>", new IcuText().words("<red>You don't</red>").toString());
	}

	@DisplayName("Quotes from the first to the last brace")
	@Test
	void quotesBraces() {
		assertEquals("use '{this} or {that}' now", new IcuText().words("use {this} or {that} now").toString());
	}

	@DisplayName("Doubles an apostrophe in a quote and takes one that follows it in")
	@Test
	void doublesApostrophesInQuotes() {
		assertEquals("'{it''s}''' ok", new IcuText().words("{it's}' ok").toString());
	}

	@DisplayName("Doubles an apostrophe that an argument follows")
	@Test
	void doublesAnApostropheBeforeAnArgument() {
		assertEquals("''{player}''", new IcuText().words("'").syntax("{player}").words("'").toString());
	}

	@DisplayName("Doubles an apostrophe that another follows")
	@Test
	void doublesAnApostropheBeforeAnother() {
		assertEquals("a''' b", new IcuText().words("a'' b").toString());
	}
}
