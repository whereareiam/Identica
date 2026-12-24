package me.whereareiam.identica.addon.dialogs.config.document;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.type.FieldType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * A field: its type alone, such as {@code code: TEXT}, or with its settings. What does not belong to its type is
 * ignored.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class FieldDocument {
	private @Nullable FieldType type;
	private @Nullable String initial;
	private @Nullable Integer maxLength;
	private @Nullable Boolean checked;
	private @Nullable String onTrue;
	private @Nullable String onFalse;
	private @Nullable List<String> options;
	private @Nullable Float start;
	private @Nullable Float end;
	private @Nullable Float step;

	/**
	 * Reads a field written as its type.
	 *
	 * @param type the type
	 * @return the field
	 * @throws IllegalArgumentException when there is no such type
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull FieldDocument of(@NotNull String type) {
		FieldDocument field = new FieldDocument();
		field.setType(ShortForm.read(FieldType.class, type));

		return field;
	}

	@NotNull DialogField toField(@NotNull String name) {
		return DialogField.builder()
				.name(name)
				.type(Objects.requireNonNullElse(type, FieldType.TEXT))
				.initial(Objects.requireNonNullElse(initial, ""))
				.maxLength(Objects.requireNonNullElse(maxLength, 32))
				.checked(Boolean.TRUE.equals(checked))
				.onTrue(Objects.requireNonNullElse(onTrue, "true"))
				.onFalse(Objects.requireNonNullElse(onFalse, "false"))
				.options(Objects.requireNonNullElse(options, List.of()))
				.start(Objects.requireNonNullElse(start, 0F))
				.end(Objects.requireNonNullElse(end, 0F))
				.step(step)
				.build();
	}
}
