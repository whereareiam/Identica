package me.whereareiam.identica.addon.dialogs.model.window;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * What a player sees of a dialog: its layout, its fields and its buttons, in display order.
 */
@Value
@Builder
public class DialogWindow {
	@NotNull @Builder.Default DialogType type = DialogType.MULTI_ACTION;
	/**
	 * Whether the player may close the dialog with Escape, which presses its {@link #exit()}.
	 */
	boolean closeWithEscape;
	@NotNull @Builder.Default AfterAction afterAction = AfterAction.NONE;
	@NotNull @Singular List<DialogField> fields;
	@NotNull @Singular List<DialogButton> buttons;

	/**
	 * Returns the button Escape presses: the second one of a confirmation, and the last one of a multi-action dialog
	 * when it leads away from the dialog, see {@link me.whereareiam.identica.addon.dialogs.type.ActionType#isLeaving()}.
	 * A multi-action dialog shows it below its other buttons.
	 *
	 * @return the button, or empty when Escape presses none
	 */
	public @NotNull Optional<DialogButton> exit() {
		return switch (type) {
			case NOTICE -> Optional.empty();
			case CONFIRMATION -> Optional.of(buttons.get(1));
			case MULTI_ACTION -> buttons.size() > 1 && buttons.getLast().getType().isLeaving() ? Optional.of(buttons.getLast()) : Optional.empty();
		};
	}

	/**
	 * Returns the buttons other than the {@link #exit()}.
	 *
	 * @return the buttons in display order
	 */
	public @NotNull List<DialogButton> actions() {
		return exit().map(exit -> buttons.stream().filter(button -> button != exit).toList()).orElse(buttons);
	}

	/**
	 * Finds a button.
	 *
	 * @param name the button's name
	 * @return the button, or empty when the dialog has none of that name
	 */
	public @NotNull Optional<DialogButton> button(@NotNull String name) {
		return buttons.stream().filter(button -> button.getName().equals(name)).findFirst();
	}
}
