package me.whereareiam.identica.addon.dialogs.model.window;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.identica.addon.dialogs.type.FieldType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One field of a dialog. What does not belong to the field's type is ignored.
 */
@Value
@Builder
public class DialogField {
	/**
	 * The field's name in its file. A command names the field's value by it, as {@code $(name)}, an answer fills the
	 * field of the prompt that has the same name, and its label has it in the language files.
	 */
	@NotNull String name;
	@NotNull FieldType type;
	/**
	 * Text a text field starts with, or the option selected when the dialog opens.
	 */
	@NotNull @Builder.Default String initial = "";
	/**
	 * Longest text a text field accepts.
	 */
	@Builder.Default int maxLength = 32;
	/**
	 * Whether a checkbox starts checked.
	 */
	boolean checked;
	/**
	 * Text a checked checkbox puts into a command.
	 */
	@NotNull @Builder.Default String onTrue = "true";
	/**
	 * Text an unchecked checkbox puts into a command.
	 */
	@NotNull @Builder.Default String onFalse = "false";
	/**
	 * Names of the options of a single-option field, in display order.
	 */
	@NotNull @Singular List<String> options;
	/**
	 * Lowest value of a slider.
	 */
	float start;
	/**
	 * Highest value of a slider.
	 */
	float end;
	/**
	 * Step between a slider's values, or {@code null} when it moves freely.
	 */
	@Nullable Float step;
}
