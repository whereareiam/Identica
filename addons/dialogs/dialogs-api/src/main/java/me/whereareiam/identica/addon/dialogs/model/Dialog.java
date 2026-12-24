package me.whereareiam.identica.addon.dialogs.model;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A configured dialog: when it asks, and what its window is made of. Its words are not part of it: they are in the
 * language files, below the dialog's {@link #textKey()}.
 */
@Value
@Builder
public class Dialog {
	private static final String TEXTS = "dialogs";

	/**
	 * The dialog's ID, the path of its file below {@code dialogs/} without the extension, such as
	 * {@code credential/login}.
	 */
	@NotNull String id;
	/**
	 * The question the dialog asks for Identica, or {@code null} for a dialog that is only shown by its ID.
	 */
	@Nullable DialogQuestion question;
	@NotNull DialogWindow window;

	/**
	 * Returns the key of the dialog's words, which are at the same path in the language files as the dialog in the
	 * addon's folder: {@code dialogs.credential.login} for {@code credential/login}.
	 *
	 * @return the key every word of the dialog starts with
	 */
	public @NotNull String textKey() {
		return TEXTS + "." + id.replace('/', '.');
	}
}
