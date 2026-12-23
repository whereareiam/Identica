package me.whereareiam.identica.addon.dialogs.rule;

import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogChooserTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Message ASKED = Message.of("credential.login.prompt");
	private static final Message WRONG = Message.of("credential.login.invalid");
	private static final List<DialogRule> RULES = List.of(
			DialogRule.builder().when("message", "credential.login.invalid").dialog("wrong").build(),
			DialogRule.builder().when("prompt", "credential:password").when("host", "event.example.net").dialog("event").build(),
			DialogRule.builder().when("prompt", "credential:password").when("scenario", "REGISTRATION").dialog(null).build(),
			DialogRule.builder().when("prompt", "credential:password").dialog("login").build(),
			DialogRule.builder().when("prompt", "test:missing").dialog("missing").build()
	);
	private static final Map<String, Dialog> DIALOGS = Map.of("login", dialog("login"), "event", dialog("event"), "wrong", dialog("wrong"));

	private final PendingScenarioService scenarios = mock(PendingScenarioService.class);
	private final Identity alice = mock(Identity.class);
	private final DialogChooser chooser = new DialogChooser(scenarios, () -> RULES, () -> DIALOGS);

	@BeforeEach
	void connectAlice() {
		when(alice.getUniqueId()).thenReturn(ALICE);
		when(scenarios.find(ALICE)).thenReturn(Optional.of(PipelineType.AUTHENTICATION));
	}

	@Test
	void picksByTheTextsThePromptAndTheHost() {
		assertEquals(Optional.of("login"), choose("credential:password", ASKED));
		assertEquals(Optional.of("wrong"), choose("credential:password", ASKED, WRONG));

		when(alice.getOrigin()).thenReturn(new ConnectionIdentity.Origin("Event.Example.Net", 25565));
		assertEquals(Optional.of("event"), choose("credential:password", ASKED));
	}

	/**
	 * A question stays in chat for a rule that shows no dialog, for a dialog no file defines and without a rule.
	 */
	@Test
	void picksNothingWhenNoDialogShowsTheQuestion() {
		assertEquals(Optional.empty(), choose("test:missing", ASKED));
		assertEquals(Optional.empty(), choose("test:unknown", ASKED));

		when(scenarios.find(ALICE)).thenReturn(Optional.of(PipelineType.REGISTRATION));
		assertEquals(Optional.empty(), choose("credential:password", ASKED));
	}

	private Optional<String> choose(String prompt, Message... messages) {
		return chooser.choose(alice, Prompt.builder().id(prompt).command("login").build(), List.of(messages));
	}

	private static Dialog dialog(String id) {
		return Dialog.builder().id(id).type(DialogType.NOTICE).title(id).afterAction(AfterAction.CLOSE).build();
	}
}
