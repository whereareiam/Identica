package me.whereareiam.identica.addon.dialogs.config.defaults;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.config.DialogDocument;
import me.whereareiam.identica.addon.dialogs.text.DialogsMessages;
import me.whereareiam.identica.addon.dialogs.text.GeneratedDialogsMessages;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
import me.whereareiam.identica.addon.dialogs.type.InputType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * What the shipped dialogs share: a multi-action form without a title, with a line that greets the player, a line that
 * says what to do, the {@code {answer}} line that says why Identica asks again, one text input named like the field of
 * the prompt it answers, one button that answers it, and a button below them that leaves the server. They have no
 * button that switches to chat; an administrator adds one to a dialog's file. Every word is a reference to the
 * language files.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DialogParts {
	static final DialogsMessages TEXTS = new GeneratedDialogsMessages();
	private static final String ANSWER = "{answer}";

	static @NotNull DialogDocument form(
			@NotNull DialogDocument dialog,
			@NotNull Message greeting,
			@NotNull Message instruction,
			@NotNull DialogDocument.Input input,
			@NotNull Message submit
	) {
		dialog.setType(DialogType.MULTI_ACTION);
		dialog.setTitle("");
		dialog.setBody(List.of(reference(greeting), reference(instruction), ANSWER));
		dialog.setInputs(List.of(input));
		dialog.setActions(List.of(action(submit, ActionType.ANSWER, "")));
		dialog.setExitAction(action(TEXTS.leave(), ActionType.DISCONNECT, reference(TEXTS.left())));
		dialog.setCloseWithEscape(false);
		dialog.setAfterAction(AfterAction.NONE);

		return dialog;
	}

	static @NotNull DialogDocument.Input password() {
		return text("password", TEXTS.password(), 64);
	}

	static @NotNull DialogDocument.Input text(@NotNull String key, @NotNull Message label, int maxLength) {
		DialogDocument.Input input = new DialogDocument.Input();
		input.setKey(key);
		input.setType(InputType.TEXT);
		input.setLabel(reference(label));
		input.setMaxLength(maxLength);

		return input;
	}

	/**
	 * Refers to a text by its key; the display that shows the dialog fills the text's values.
	 */
	static @NotNull String reference(@NotNull Message message) {
		return "{@" + message.getKey() + "}";
	}

	private static DialogDocument.Action action(Message label, ActionType type, String value) {
		DialogDocument.Action action = new DialogDocument.Action();
		action.setLabel(reference(label));
		action.setType(type);
		action.setValue(value);

		return action;
	}
}
