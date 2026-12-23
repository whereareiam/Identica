package me.whereareiam.identica.addon.dialogs.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A configured dialog. Its texts are written like a text in a language file: MiniMessage with {@code {placeholders}},
 * and {@code {@key}} for a text of the language files. They are worded for each player it is shown to; a body line that
 * is empty then is left out. A dialog that shows messages has their values, {@code {message}}, their own text, and
 * {@code {answer}}, the dialog's texts for them from {@link #getAnswers()}.
 */
@Value
@Builder
public class Dialog {
	/**
	 * The dialog's ID, the name of its file without the extension.
	 */
	@NotNull String id;
	@NotNull DialogType type;
	@NotNull String title;
	/**
	 * Lines of text above the inputs.
	 */
	@NotNull @Singular("body") List<String> body;
	@NotNull @Singular List<DialogInput> inputs;
	/**
	 * Buttons in display order: the button of a notice, the confirming button of a confirmation, or every button of
	 * a multi-action dialog.
	 */
	@NotNull @Singular List<DialogAction> actions;
	/**
	 * The declining button of a confirmation, or the button below a multi-action dialog's buttons; the client
	 * presses it when the player closes the dialog with Escape.
	 */
	@Nullable DialogAction exitAction;
	/**
	 * Texts for {@code {answer}}, by the key of a message the dialog shows, such as {@code credential.login.invalid} for
	 * a wrong password. Messages the dialog has no text for leave {@code {answer}} empty.
	 */
	@NotNull @Singular Map<String, String> answers;
	/**
	 * Whether the player may close the dialog with Escape.
	 */
	boolean closeWithEscape;
	@NotNull AfterAction afterAction;
}
