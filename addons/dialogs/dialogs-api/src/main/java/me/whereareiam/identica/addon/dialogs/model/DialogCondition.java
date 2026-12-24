package me.whereareiam.identica.addon.dialogs.model;

import lombok.Value;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;

/**
 * One condition: what it looks at, and the values it accepts.
 */
@Value
public class DialogCondition {
	@NotNull ConditionType type;
	/**
	 * The accepted values, compared ignoring case.
	 */
	@NotNull List<String> values;

	/**
	 * Tells whether the condition holds.
	 *
	 * @param present what the question or connection has for the condition's type, none when it is not known
	 * @return whether one of them is accepted
	 */
	public boolean matches(@NotNull Set<String> present) {
		return present.stream().anyMatch(value -> values.stream().anyMatch(value::equalsIgnoreCase));
	}
}
