package me.whereareiam.identica.common.config.migration.text.source;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * The one pattern earlier texts wrote every time in, which is now part of each text that shows a time.
 */
@RequiredArgsConstructor
public final class EarlierDates {
	private static final String DEFAULT = "dd.MM.yyyy HH:mm:ss";

	private final @NotNull EarlierTextTable table;
	private final @NotNull EarlierDocuments documents;

	/**
	 * Returns the pattern.
	 *
	 * @return the installation's pattern, or the default without a valid one
	 */
	public @NotNull String pattern() {
		return edited().map(documents::text).filter(EarlierDates::isValid).orElse(DEFAULT);
	}

	/**
	 * Returns the address of a pattern that cannot be used.
	 *
	 * @return the address, empty when the pattern is valid
	 */
	public @NotNull Optional<String> invalid() {
		return edited().filter(address -> !isValid(documents.text(address)));
	}

	private Optional<String> edited() {
		return table.getDateTime().stream().filter(documents::isEdited).findFirst();
	}

	private static boolean isValid(String pattern) {
		if (pattern.isBlank() || pattern.contains("{") || pattern.contains("}")) return false;

		try {
			DateTimeFormatter.ofPattern(pattern);
			return true;
		} catch (IllegalArgumentException invalid) {
			return false;
		}
	}
}
