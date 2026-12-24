package me.whereareiam.identica.addon.dialogs.platform;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The words of a dialog for the player it is shown to, in their language, with the values it was shown with.
 */
public interface DialogText {
	/**
	 * Returns the dialog's title.
	 *
	 * @return the title, empty when the dialog has none
	 */
	@NotNull Component title();

	/**
	 * Returns the lines above the fields.
	 *
	 * @return the lines with text, in order
	 */
	@NotNull List<Component> body();

	/**
	 * Returns the label of a field.
	 *
	 * @param field the field's name
	 * @return the label
	 */
	@NotNull Component field(@NotNull String field);

	/**
	 * Returns what an option of a field is shown with.
	 *
	 * @param field  the field's name
	 * @param option the option's name
	 * @return the option's text
	 */
	@NotNull Component option(@NotNull String field, @NotNull String option);

	/**
	 * Returns the label of a button.
	 *
	 * @param button the button's name
	 * @return the label
	 */
	@NotNull Component button(@NotNull String button);
}
