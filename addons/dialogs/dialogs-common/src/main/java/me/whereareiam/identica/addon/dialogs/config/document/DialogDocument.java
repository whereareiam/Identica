package me.whereareiam.identica.addon.dialogs.config.document;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * One file below {@code dialogs/}: what a dialog has to do with Identica's questions, and what its window is made of.
 * Its words are in the language files.
 */
@Getter
@Setter
@ToString
public class DialogDocument {
	/** What a text's key can be made of, since the dialog's words are found by its path. */
	private static final Pattern ID = Pattern.compile("[\\p{L}\\p{N}_-]+(/[\\p{L}\\p{N}_-]+)*");

	private @Nullable QuestionDocument question;
	private @Nullable WindowDocument window;

	/**
	 * Returns the dialog as the addon uses it.
	 *
	 * @param id the dialog's ID, the path of its file below {@code dialogs/} without the extension
	 * @return the dialog
	 * @throws IllegalArgumentException when the file describes no dialog the client can show; the message says why
	 */
	public @NotNull Dialog toDialog(@NotNull String id) {
		if (window == null) throw new IllegalArgumentException("it has no window");
		if (!ID.matcher(id).matches()) throw new IllegalArgumentException("its path may only have letters, digits, - and _");

		return Dialog.builder()
				.id(id)
				.question(question == null ? null : question.toQuestion())
				.window(window.toWindow())
				.build();
	}
}
