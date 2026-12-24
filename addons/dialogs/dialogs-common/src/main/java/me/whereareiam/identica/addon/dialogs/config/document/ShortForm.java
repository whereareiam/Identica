package me.whereareiam.identica.addon.dialogs.config.document;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Reads the type a field or button is written as when it has nothing else to say, such as {@code submit: ANSWER}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ShortForm {
	/**
	 * Reads a type.
	 *
	 * @param types   the types there are
	 * @param written what the file has
	 * @return the type
	 * @throws IllegalArgumentException when it is none of them; the message names them
	 */
	static <T extends Enum<T>> @NotNull T read(@NotNull Class<T> types, @NotNull String written) {
		return Arrays.stream(types.getEnumConstants())
				.filter(type -> type.name().equals(written))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("there is no type " + written + ", only "
						+ Arrays.stream(types.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "))));
	}
}
