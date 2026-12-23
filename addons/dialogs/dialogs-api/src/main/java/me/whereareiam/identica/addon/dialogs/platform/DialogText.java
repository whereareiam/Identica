package me.whereareiam.identica.addon.dialogs.platform;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * Words the texts of a dialog for the player it is shown to, in their language, with the values it was shown with.
 */
@FunctionalInterface
public interface DialogText {
	/**
	 * Renders one text of the dialog.
	 *
	 * @param text the text as the dialog has it
	 * @return the rendered component
	 */
	@NotNull Component render(@NotNull String text);
}
