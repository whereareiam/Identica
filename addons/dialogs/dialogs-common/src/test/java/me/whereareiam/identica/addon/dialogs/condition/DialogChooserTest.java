package me.whereareiam.identica.addon.dialogs.condition;

import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogCondition;
import me.whereareiam.identica.addon.dialogs.model.DialogQuestion;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.PendingScenarioService;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogChooserTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Message ASKED = Message.of("credential.login.prompt");
	private static final Message ATTEMPTS = Message.of("credential.login.attempts-remaining");
	private static final Message WRONG = Message.of("credential.login.invalid");
	private static final DialogCondition PASSWORD = new DialogCondition(ConditionType.PROMPT, List.of("Credential:password", "credential:old-password"));
	private static final Map<String, Dialog> DIALOGS = Stream.of(
			dialog("login", DialogQuestion.builder().condition(PASSWORD).build()),
			dialog("another-login", DialogQuestion.builder().condition(PASSWORD).condition(host("other.example.net")).build()),
			dialog("event/login", DialogQuestion.builder().condition(PASSWORD).condition(host("event.example.net")).build()),
			dialog("event/wrong", DialogQuestion.builder().condition(PASSWORD).condition(host("event.example.net"))
					.condition(new DialogCondition(ConditionType.MESSAGE, List.of("credential.login.invalid"))).build()),
			dialog("move", DialogQuestion.builder().condition(PASSWORD)
					.condition(new DialogCondition(ConditionType.SCENARIO, List.of("migration"))).build()),
			dialog("only-errors", DialogQuestion.builder().error("login", List.of("credential.login")).build()),
			dialog("by-name", null)
	).collect(Collectors.toMap(Dialog::getId, Function.identity()));

	private final PendingScenarioService scenarios = mock(PendingScenarioService.class);
	private final Identity alice = mock(Identity.class);
	private final DialogChooser chooser = new DialogChooser(scenarios, () -> DIALOGS);

	@BeforeEach
	void connectAlice() {
		when(alice.getUniqueId()).thenReturn(ALICE);
		when(scenarios.find(ALICE)).thenReturn(Optional.of(PipelineType.AUTHENTICATION));
	}

	/**
	 * A question may be asked with several texts, such as a wrong password and the attempts left; a condition holds
	 * when any of them is accepted.
	 */
	@Test
	void picksTheDialogWithTheMostConditionsThatAllHold() {
		assertEquals(Optional.of("login"), choose("credential:password", ASKED));

		when(alice.getOrigin()).thenReturn(new ConnectionIdentity.Origin("Event.Example.Net", 25565));
		assertEquals(Optional.of("event/login"), choose("credential:password", ASKED));
		assertEquals(Optional.of("event/wrong"), choose("credential:password", ATTEMPTS, WRONG));

		when(scenarios.find(ALICE)).thenReturn(Optional.of(PipelineType.MIGRATION));
		assertEquals(Optional.of("event/login"), choose("credential:password", ASKED), "the first by name of two as narrow");
	}

	@Test
	void picksNothingForAQuestionNoDialogAsks() {
		assertEquals(Optional.empty(), choose("test:unknown", ASKED));
		assertEquals(Optional.of("login"), choose("credential:old-password", ASKED));
	}

	private Optional<String> choose(String prompt, Message... messages) {
		return chooser.choose(alice, Prompt.builder().id(prompt).command("login").build(), List.of(messages));
	}

	private static DialogCondition host(String host) {
		return new DialogCondition(ConditionType.HOST, List.of(host));
	}

	private static Dialog dialog(String id, DialogQuestion question) {
		return Dialog.builder().id(id).question(question).window(DialogWindow.builder().build()).build();
	}
}
