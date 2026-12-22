package me.whereareiam.identica.common.config.migration.text;

import me.whereareiam.identica.logging.Logger;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The edited texts that have no place in the language files, or lost a part on the way, by the file that still holds
 * them.
 */
final class LeftOutTexts {
	private final Map<Path, Set<String>> texts = new LinkedHashMap<>();

	/**
	 * Adds a text, or the part of one.
	 *
	 * @param file the backup that holds the text
	 * @param text its place in the file, with the part in parentheses when the rest was carried over
	 */
	void add(@NotNull Path file, @NotNull String text) {
		texts.computeIfAbsent(file, ignored -> new LinkedHashSet<>()).add(text);
	}

	/**
	 * Names the texts in the console, in one warning for each file.
	 */
	void warn() {
		texts.forEach((file, left) -> Logger.warn(
				"These changed texts have no place in the language files, or not all of it, and need a look: %s. You find them as they were in %s",
				String.join(", ", left),
				file
		));
	}
}
