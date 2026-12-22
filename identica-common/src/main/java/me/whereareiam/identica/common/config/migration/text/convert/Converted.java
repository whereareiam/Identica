package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * An earlier text as a language file holds it.
 */
@Value
@RequiredArgsConstructor
public class Converted {
	/** The text, its lines separated by line breaks. */
	@NotNull String text;
	/** The earlier words of each button the text had, by its placeholder. */
	@NotNull Map<String, String> buttons;
	/** What of the earlier text could not be carried over, in words for the console. */
	@NotNull List<String> lost;
}
