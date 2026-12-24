package me.whereareiam.identica.addon.dialogs.config.document;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * A button: what it does alone, such as {@code submit: ANSWER}, or with its value, such as
 * {@code shop: { type: URL, value: "https://example.net" }}.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class ButtonDocument {
	private @Nullable ActionType type;
	private @Nullable String value;

	/**
	 * Reads a button written as what it does.
	 *
	 * @param type what it does
	 * @return the button
	 * @throws IllegalArgumentException when there is no such type
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ButtonDocument of(@NotNull String type) {
		ButtonDocument button = new ButtonDocument();
		button.setType(ShortForm.read(ActionType.class, type));

		return button;
	}

	@NotNull DialogButton toButton(@NotNull String name) {
		return new DialogButton(name, Objects.requireNonNullElse(type, ActionType.CLOSE), Objects.requireNonNullElse(value, ""));
	}
}
