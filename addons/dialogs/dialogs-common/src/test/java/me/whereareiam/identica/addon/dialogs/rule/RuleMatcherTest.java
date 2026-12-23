package me.whereareiam.identica.addon.dialogs.rule;

import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleMatcherTest {
	private static final DialogRule EVENT_LOGIN = rule(Map.of("prompt", "credential:password", "host", "event.example.net"), "event-login");
	private static final DialogRule LOGIN = rule(Map.of("prompt", "credential:password"), "login");
	private static final DialogRule WRONG = rule(Map.of("message", "credential.login.invalid"), "wrong");

	@Test
	void picksTheFirstRuleWhoseConditionsMatchIgnoringCase() {
		List<DialogRule> rules = List.of(EVENT_LOGIN, LOGIN, WRONG);

		assertEquals(Optional.of(EVENT_LOGIN), RuleMatcher.first(rules, Map.of("prompt", Set.of("CREDENTIAL:password"), "host", Set.of("Event.Example.Net"))));
		assertEquals(Optional.of(LOGIN), RuleMatcher.first(rules, Map.of("prompt", Set.of("credential:password"), "host", Set.of("play.example.net"))));
	}

	/**
	 * A question may be asked with several texts, such as a wrong password and the attempts left.
	 */
	@Test
	void matchesAnyOfTheTextsThatAsk() {
		assertEquals(Optional.of(WRONG), RuleMatcher.first(List.of(WRONG), Map.of("message", Set.of("credential.login.attempts-remaining", "credential.login.invalid"))));
		assertEquals(Optional.empty(), RuleMatcher.first(List.of(WRONG), Map.of("message", Set.of("credential.login.attempts-remaining"))));
	}

	@Test
	void neverMatchesAConditionOnAnAttributeTheQuestionDoesNotHave() {
		assertEquals(Optional.empty(), RuleMatcher.first(List.of(EVENT_LOGIN), Map.of("prompt", Set.of("credential:password"))));
	}

	private static DialogRule rule(Map<String, String> when, String dialog) {
		return DialogRule.builder().when(when).dialog(dialog).build();
	}
}
