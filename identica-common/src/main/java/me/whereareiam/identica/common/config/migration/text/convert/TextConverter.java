package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes earlier texts as language files write them: the prefix and the lines disconnect screens share become
 * references, placeholders get their new names, times their pattern, and what would be read as a placeholder but is
 * none stays the words it was.
 */
@RequiredArgsConstructor
public final class TextConverter {
	private static final Pattern ARGUMENT = Pattern.compile("\\{([A-Za-z_]\\w*)[,}]");
	private static final Pattern DATE = Pattern.compile("(\\{\\w+, date, )[^}]*}");

	private final @NotNull SharedLines shared;
	/** Pattern the earlier texts wrote times in. */
	private final @NotNull String dateTime;

	/**
	 * Converts an earlier text.
	 *
	 * @param text      where the text goes
	 * @param earlier   the earlier text
	 * @param shipped   the default of the new text
	 * @param clickable whether the text was clickable by default, so that Identica adds the click itself
	 * @param labels    the earlier words of the text's labels, by their names
	 * @return the text for the language file
	 */
	public @NotNull Converted convert(
			@NotNull EarlierText text,
			@NotNull String earlier,
			@NotNull String shipped,
			boolean clickable,
			@NotNull Map<String, String> labels
	) {
		List<String> lost = new ArrayList<>();
		Clicks clicks = new Clicks(text.getButtons());
		String remaining = clicks.remove(until(text, earlier, lost));
		if (clicks.isRemoved() && !clickable) lost.add("without its click");

		Set<String> known = arguments(shipped);
		known.addAll(text.getArguments());
		known.addAll(clicks.getWords().keySet());

		LineConverter converter = new LineConverter(text, known, inserted(text, labels), pattern());
		List<String> lines = new ArrayList<>();
		for (String line : remaining.split("\n", -1)) {
			String converted = shared.contains(line) ? shared.reference(line) : converter.convert(line);
			// A line that only held a placeholder that stands for nothing goes with it.
			if (converted.isBlank() && !line.isBlank()) continue;

			lines.add(converted);
		}
		lost.addAll(converter.getUnknown());

		return new Converted(String.join("\n", lines), Map.copyOf(clicks.getWords()), List.copyOf(lost));
	}

	/**
	 * Converts words that stand on their own, such as a button or the prefix.
	 *
	 * @param earlier the earlier words
	 * @return the text for the language file
	 */
	public @NotNull String words(@NotNull String earlier) {
		String placeholder = "{" + LineConverter.PREFIX + "}";
		IcuText converted = new IcuText();
		int position = 0;
		for (int next = earlier.indexOf(placeholder); next >= 0; next = earlier.indexOf(placeholder, position)) {
			converted.words(earlier.substring(position, next)).syntax(LineConverter.PREFIX_REFERENCE);
			position = next + placeholder.length();
		}

		return converted.words(earlier.substring(position)).toString();
	}

	/**
	 * Writes the times of a new text in the earlier pattern.
	 *
	 * @param shipped a text of a language file
	 * @return the text with the pattern of each time replaced
	 */
	public @NotNull String dated(@NotNull String shipped) {
		return DATE.matcher(shipped).replaceAll(date -> Matcher.quoteReplacement(date.group(1) + pattern() + "}"));
	}

	private Map<String, String> inserted(EarlierText text, Map<String, String> labels) {
		Map<String, String> inserted = new LinkedHashMap<>();
		text.getInsert().forEach((name, syntax) -> {
			String complete = syntax;
			for (Map.Entry<String, String> label : labels.entrySet())
				complete = complete.replace("%" + label.getKey() + "%", words(label.getValue()));
			inserted.put(name, complete);
		});

		return inserted;
	}

	// An apostrophe is doubled in a pattern, as it is in a text.
	private String pattern() {
		return dateTime.replace("'", "''");
	}

	/** Returns the lines above the one that held the rest of the earlier text. */
	private static String until(EarlierText text, String earlier, List<String> lost) {
		if (text.getUntil() == null) return earlier;

		List<String> lines = List.of(earlier.split("\n", -1));
		int end = 0;
		while (end < lines.size() && !lines.get(end).contains(text.getUntil())) end++;
		boolean more = lines.stream()
				.skip(end)
				.anyMatch(line -> !line.isBlank() && !LineConverter.PLACEHOLDER.matcher(line.trim()).matches());
		if (more) lost.add("without what follows " + text.getUntil());

		return String.join("\n", lines.subList(0, end));
	}

	private static Set<String> arguments(String shipped) {
		Set<String> names = new HashSet<>();
		Matcher arguments = ARGUMENT.matcher(shipped);
		while (arguments.find()) names.add(arguments.group(1));

		return names;
	}
}
