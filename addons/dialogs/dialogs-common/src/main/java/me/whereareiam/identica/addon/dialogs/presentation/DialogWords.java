package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.addon.dialogs.text.GeneralDialogMessages;
import me.whereareiam.identica.addon.dialogs.text.GeneratedGeneralDialogMessages;
import me.whereareiam.keystone.type.part.PartKind.Viewer;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The words of a dialog for one viewer, from the language files at the dialog's {@link Dialog#textKey()}: a word is
 * found by where the part it belongs to stands in the dialog's file, such as {@code window.buttons.submit}. A title and
 * a body are optional; every field, option and button has a word.
 */
@RequiredArgsConstructor
final class DialogWords implements DialogText {
	private static final GeneralDialogMessages GENERAL = new GeneratedGeneralDialogMessages();

	private final Viewer viewer;
	private final Dialog dialog;
	/** What {@code {error}} and {@code {message}} stand for. */
	private final Map<String, Value> values;
	/** Whether the language files have a text. */
	private final Predicate<String> known;

	@Override
	public @NotNull Component title() {
		return optional("title");
	}

	@Override
	public @NotNull List<Component> body() {
		return ComponentLines.of(optional("body"));
	}

	@Override
	public @NotNull Component field(@NotNull String field) {
		return word("fields." + field);
	}

	@Override
	public @NotNull Component option(@NotNull String field, @NotNull String option) {
		return word("options." + field + "." + option);
	}

	@Override
	public @NotNull Component button(@NotNull String button) {
		return word("buttons." + button);
	}

	/**
	 * Returns the reason a disconnect button leaves with: its value, or the text all dialogs share.
	 */
	@NotNull Component reason(@NotNull DialogButton button) {
		return text(button.getValue().isEmpty() ? Content.of(GENERAL.left()) : Content.of(button.getValue()));
	}

	/**
	 * Returns the texts of Identica the dialog stands for.
	 */
	@NotNull Component message() {
		return text(Content.of("{" + DialogKind.MESSAGE + "}"));
	}

	private Component optional(String part) {
		return known.test(key(part)) ? word(part) : Component.empty();
	}

	private Component word(String part) {
		return text(Content.of("{@" + key(part) + "}"));
	}

	private String key(String part) {
		return dialog.textKey() + ".window." + part;
	}

	private Component text(Content content) {
		return viewer.text(content, values);
	}
}
