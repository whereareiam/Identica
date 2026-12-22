package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * The first and the last line every disconnect screen shares, which each earlier screen held itself and which are
 * texts of their own now.
 */
@Value
public class SharedLines {
	private static final String HEADER = "{@general.header}";
	private static final String FOOTER = "{@general.footer}";

	/** The first line. */
	@NotNull String header;
	/** The last line. */
	@NotNull String footer;

	/**
	 * Tells whether a line is one of them.
	 *
	 * @param line a line of an earlier text
	 * @return whether the line is shared
	 */
	boolean contains(@NotNull String line) {
		return line.equals(header) || line.equals(footer);
	}

	/**
	 * Returns the reference to a shared line.
	 *
	 * @param line one of the two
	 * @return the reference as a language file writes it
	 */
	@NotNull String reference(@NotNull String line) {
		return line.equals(header) ? HEADER : FOOTER;
	}
}
