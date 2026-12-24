package me.whereareiam.identica.addon.dialogs.model.window;

import lombok.Value;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import org.jetbrains.annotations.NotNull;

/**
 * A button of a dialog and what it does.
 */
@Value
public class DialogButton {
	/**
	 * The button's name in its file, which its label has in the language files.
	 */
	@NotNull String name;
	@NotNull ActionType type;
	/**
	 * The command without its slash, the URL, the text to copy or the reason of a disconnect; empty for the other types.
	 */
	@NotNull String value;
}
