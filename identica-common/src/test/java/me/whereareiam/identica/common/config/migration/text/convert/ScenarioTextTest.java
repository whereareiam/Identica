package me.whereareiam.identica.common.config.migration.text.convert;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Scenario Text")
class ScenarioTextTest {
	@DisplayName("Texts that agree become a plain one")
	@Test
	void joinsEqualTexts() {
		assertEquals("a\nb", ScenarioText.join(texts("a\nb", "a\nb", "a\nb")));
	}

	@DisplayName("Texts with as many lines select only the lines that differ")
	@Test
	void selectsDifferentLines() {
		assertEquals("a\n{scenario, select, REGISTRATION {b} MIGRATION {c} other {b}}", ScenarioText.join(texts("a\nb", "a\nc", "a\nb")));
	}

	@DisplayName("Texts with other numbers of lines are selected as a whole")
	@Test
	void selectsWholeTexts() {
		assertEquals("{scenario, select, REGISTRATION {a\nb} MIGRATION {a} other {a}}", ScenarioText.join(texts("a\nb", "a", "a")));
	}

	private static Map<String, String> texts(String registration, String migration, String other) {
		Map<String, String> texts = new LinkedHashMap<>();
		texts.put("REGISTRATION", registration);
		texts.put("MIGRATION", migration);
		texts.put("other", other);

		return texts;
	}
}
