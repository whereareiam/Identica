package me.whereareiam.identica.addon.dialogs.config.document;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The {@code window} of a dialog. A field the file leaves out takes the value {@link #toWindow()} names: a
 * multi-action dialog that Escape cannot close and that stays open after a button.
 */
@Getter
@Setter
@ToString
public class WindowDocument {
	/** What Minecraft accepts as the name of a field; it drops the connection of a player shown another one. */
	private static final Pattern FIELD_NAME = Pattern.compile("[a-zA-Z0-9_]+");

	private @Nullable DialogType type;
	private @Nullable Boolean closeWithEscape;
	private @Nullable AfterAction afterAction;
	private @Nullable Map<String, FieldDocument> fields;
	private @Nullable Map<String, ButtonDocument> buttons;

	@NotNull DialogWindow toWindow() {
		DialogWindow.DialogWindowBuilder window = DialogWindow.builder()
				.type(Objects.requireNonNullElse(type, DialogType.MULTI_ACTION))
				.closeWithEscape(Boolean.TRUE.equals(closeWithEscape))
				.afterAction(Objects.requireNonNullElse(afterAction, AfterAction.NONE));
		Objects.requireNonNullElse(fields, Map.<String, FieldDocument>of()).forEach((name, field) -> window.field(field.toField(name)));
		Objects.requireNonNullElse(buttons, Map.<String, ButtonDocument>of()).forEach((name, button) -> window.button(button.toButton(name)));

		return checked(window.build());
	}

	// A client refuses a dialog that lacks the buttons its type shows as well.
	private static DialogWindow checked(DialogWindow window) {
		for (DialogField field : window.getFields())
			if (!FIELD_NAME.matcher(field.getName()).matches())
				throw new IllegalArgumentException("the name of the field " + field.getName() + " may only have letters, digits and _");

		int needed = switch (window.getType()) {
			case NOTICE -> 0;
			case MULTI_ACTION -> 1;
			case CONFIRMATION -> 2;
		};
		int present = window.getButtons().size();
		if (present < needed)
			throw new IllegalArgumentException("a window of the type " + window.getType() + " needs at least " + needed + " in buttons, not " + present);

		return window;
	}
}
