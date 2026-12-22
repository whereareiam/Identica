package me.whereareiam.identica.common.config.migration.text.convert;

import org.jetbrains.annotations.NotNull;

/**
 * Writes a text of a language file from pieces: words, which show as they are, and arguments. Braces in words are
 * quoted with apostrophes, and an apostrophe is doubled where it would start such a quote.
 */
final class IcuText {
	private final StringBuilder written = new StringBuilder();
	private final StringBuilder words = new StringBuilder();

	/**
	 * Adds words.
	 *
	 * @param added the words as a reader sees them
	 * @return this text
	 */
	@NotNull IcuText words(@NotNull String added) {
		words.append(added);

		return this;
	}

	/**
	 * Adds something already written as language files write it, such as {@code {player}}.
	 *
	 * @param syntax the piece
	 * @return this text
	 */
	@NotNull IcuText syntax(@NotNull String syntax) {
		flush();
		written.append(syntax);

		return this;
	}

	/** Returns the text as a language file holds it. */
	@Override
	public @NotNull String toString() {
		flush();

		return written.toString();
	}

	private void flush() {
		String text = words.toString();
		words.setLength(0);

		int first = 0;
		while (first < text.length() && !isBrace(text.charAt(first))) first++;
		apostrophes(text.substring(0, first));
		if (first == text.length()) return;

		int end = Math.max(text.lastIndexOf('{'), text.lastIndexOf('}')) + 1;
		// An apostrophe right after the closing one would be read as part of the quote.
		while (end < text.length() && text.charAt(end) == '\'') end++;
		written.append('\'').append(text.substring(first, end).replace("'", "''")).append('\'');
		apostrophes(text.substring(end));
	}

	// The end counts as a brace: an argument, a quote or the end of a branch may follow.
	private void apostrophes(String text) {
		for (int index = 0; index < text.length(); index++) {
			char current = text.charAt(index);
			written.append(current);
			if (current != '\'') continue;

			boolean last = index + 1 == text.length();
			if (last || text.charAt(index + 1) == '\'' || text.charAt(index + 1) == '|') written.append('\'');
		}
	}

	private static boolean isBrace(char character) {
		return character == '{' || character == '}';
	}
}
