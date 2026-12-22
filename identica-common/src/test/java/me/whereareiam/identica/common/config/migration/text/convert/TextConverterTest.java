package me.whereareiam.identica.common.config.migration.text.convert;

import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Text Converter")
class TextConverterTest {
	private final TextConverter converter = new TextConverter(new SharedLines("<green>Mine", "<gray>example.com"), "dd.MM 'at' HH:mm");
	private final EarlierText text = new EarlierText();

	@DisplayName("The prefix and the lines screens share become references")
	@Test
	void referencesSharedTexts() {
		assertEquals("{@general.header}\n\n{@general.prefix}Hello\n{@general.footer}",
				convert("<green>Mine\n\n{prefix}Hello\n<gray>example.com", "").getText());
	}

	@DisplayName("Placeholders get their new names and those the text does not know stay words")
	@Test
	void renamesPlaceholders() {
		text.setRename(Map.of("content", "permission"));

		Converted converted = convert("{content} {count} {scope}", "{permission} {count, number}");

		assertEquals("{permission} {count} '{scope}'", converted.getText());
		assertEquals(List.of("{scope} is shown as it is written"), converted.getLost());
	}

	@DisplayName("Times keep the pattern of the earlier texts")
	@Test
	void formatsTimes() {
		text.setDates(Set.of("created"));

		assertEquals("since {created, date, dd.MM ''at'' HH:mm}", convert("since {created}", "").getText());
		assertEquals("<gray>{created, date, dd.MM ''at'' HH:mm}</gray>", converter.dated("<gray>{created, date, yyyy-MM-dd}</gray>"));
	}

	@DisplayName("A placeholder that stands for nothing takes its line or the tags around it along")
	@Test
	void removesEmptyPlaceholders() {
		text.setInsert(Map.of("primary", ""));

		assertEquals("a\nb", convert("a\n{primary}\nb <green>{primary}</green>", "").getText());
	}

	@DisplayName("A label is written where its placeholder was")
	@Test
	void insertsLabels() {
		text.setInsert(Map.of("status", "{restricted, select, true {%yes%} other {%no%}}"));

		assertEquals("is {restricted, select, true {'{closed}'} other {open}}",
				converter.convert(text, "is {status}", "", false, Map.of("yes", "{closed}", "no", "open")).getText());
	}

	@DisplayName("Only the lines above the rest of the earlier text are taken, and own words below it are named")
	@Test
	void stopsAtTheRest() {
		text.setUntil("{commands}");

		Converted withFooter = convert("Help\n \n{commands}\n{pagination}\nmy footer", "");
		assertEquals("Help\n ", withFooter.getText());
		assertEquals(List.of("without what follows {commands}"), withFooter.getLost());
		assertEquals(List.of(), convert("Help\n{commands}\n{pagination}", "").getLost());
	}

	@DisplayName("A click taken out is named only when the text was not clickable by default")
	@Test
	void namesRemovedClicks() {
		String earlier = "<click:run_command:/identica help>help</click>";

		assertEquals(List.of("without its click"), convert(earlier, "").getLost());
		assertEquals(List.of(), converter.convert(text, earlier, "", true, Map.of()).getLost());
	}

	private Converted convert(String earlier, String shipped) {
		return converter.convert(text, earlier, shipped, false, Map.of());
	}
}
