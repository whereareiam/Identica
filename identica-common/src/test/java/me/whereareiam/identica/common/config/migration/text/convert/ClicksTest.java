package me.whereareiam.identica.common.config.migration.text.convert;

import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Clicks")
class ClicksTest {
	@DisplayName("Keeps a click of the admin's own")
	@ParameterizedTest
	@ValueSource(strings = {
			"<click:open_url:'https://example.com'>Discord</click>",
			"<click:suggest_command:'/login '>Log in</click>",
			"Closed twice</click>"
	})
	void keepsOwnClicks(String text) {
		Clicks clicks = new Clicks(Map.of());

		assertEquals(text, clicks.remove(text));
		assertFalse(clicks.isRemoved());
	}

	@DisplayName("Takes out a click that runs Identica's command or needs a placeholder")
	@ParameterizedTest
	@ValueSource(strings = {
			"<click:run_command:/identica help 2>next</click>",
			"<click:run_command:'/2fa {optionId}'>next</click>",
			"<click:run_command:\"/identica help\">next"
	})
	void removesIdenticaClicks(String text) {
		Clicks clicks = new Clicks(Map.of());

		assertEquals("next", clicks.remove(text));
		assertTrue(clicks.isRemoved());
	}

	@DisplayName("Keeps a click inside one it takes out")
	@Test
	void keepsANestedClick() {
		assertEquals("a <click:open_url:b>c</click> d",
				new Clicks(Map.of()).remove("<click:run_command:/identica x>a <click:open_url:b>c</click> d</click>"));
	}

	@DisplayName("Puts a button's placeholder where its words were")
	@Test
	void replacesButtons() {
		Clicks clicks = new Clicks(Map.of("confirm", button("confirm"), "cancel", button("cancel")));

		String text = clicks.remove("<click:run_command:/identica account delete confirm>[YES]</click> or "
				+ "<click:run_command:/identica account delete cancel>[NO]\nnext line");

		assertEquals("{confirm} or {cancel}\nnext line", text);
		assertEquals(Map.of("confirm", "[YES]", "cancel", "[NO]"), clicks.getWords());
		assertFalse(clicks.isRemoved());
	}

	private static EarlierText.Button button(String click) {
		EarlierText.Button button = new EarlierText.Button();
		button.setClick(click);

		return button;
	}
}
