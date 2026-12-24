package me.whereareiam.identica.addon.dialogs.config.document;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.DialogCondition;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reads conditions written by name. A name that is no condition is refused: left out, it would let a dialog ask
 * players it was not meant for.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Conditions {
	static @NotNull List<DialogCondition> read(@NotNull Map<String, OneOrSeveral> written, @NotNull Set<ConditionType> known) {
		return written.entrySet().stream()
				.map(condition -> new DialogCondition(type(condition.getKey(), known), condition.getValue().getValues()))
				.toList();
	}

	private static ConditionType type(String name, Set<ConditionType> known) {
		return known.stream()
				.filter(type -> name(type).equals(name))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("there is no condition " + name + " here, only "
						+ known.stream().map(Conditions::name).sorted().collect(Collectors.joining(", "))));
	}

	private static String name(ConditionType type) {
		return type.name().toLowerCase(Locale.ROOT);
	}
}
