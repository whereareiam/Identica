package me.whereareiam.identica.addon.dialogs.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * What a dialog has to do with Identica's questions: which ones it asks, and which of Identica's texts it has words of
 * its own for when a player is asked again.
 */
@Value
@Builder
public class DialogQuestion {
	/**
	 * Which questions the dialog asks: every condition has to match. Without one, the dialog asks nothing by itself.
	 * When several dialogs match, the one with the most conditions asks.
	 */
	@NotNull @Singular List<DialogCondition> conditions;
	/**
	 * Groups of errors by name, each with the starts of the keys of Identica's texts that belong to it, such as
	 * {@code credential.password}. A text shows the word of its own name in the group: with the group {@code password},
	 * {@code credential.password.too-short} shows the word {@code errors.password.too-short} of the dialog.
	 */
	@NotNull @Singular Map<String, List<String>> errors;
}
