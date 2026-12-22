package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts the placeholders in the lines of one earlier text.
 */
@RequiredArgsConstructor
final class LineConverter {
	static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z_]\\w*)}");
	static final String PREFIX = "prefix";
	static final String PREFIX_REFERENCE = "{@general.prefix}";

	private static final Pattern EMPTIED = Pattern.compile(" *<(\\w+)></\\1>");

	private final @NotNull EarlierText text;
	/** Placeholders the new text knows. */
	private final @NotNull Set<String> known;
	/** What is written in place of earlier placeholders, as language files write it. */
	private final @NotNull Map<String, String> inserted;
	/** Pattern of times, as language files write it. */
	private final @NotNull String pattern;

	/** The placeholders no text has any more, which stay the words they are. */
	@Getter
	private final List<String> unknown = new ArrayList<>();

	/**
	 * Converts a line.
	 *
	 * @param line a line of the earlier text
	 * @return the line as a language file holds it
	 */
	@NotNull String convert(@NotNull String line) {
		IcuText converted = new IcuText();
		boolean emptied = false;
		int position = 0;
		Matcher placeholders = PLACEHOLDER.matcher(line);
		while (placeholders.find()) {
			converted.words(line.substring(position, placeholders.start()));
			position = placeholders.end();

			String name = placeholders.group(1);
			placeholder(name, converted);
			emptied |= "".equals(inserted.get(name));
		}
		String written = converted.words(line.substring(position)).toString();

		// A placeholder that stands for nothing leaves the tags around it empty.
		return emptied ? EMPTIED.matcher(written).replaceAll("") : written;
	}

	private void placeholder(String name, IcuText converted) {
		String renamed = text.getRename().getOrDefault(name, name);
		if (inserted.containsKey(name)) {
			converted.syntax(inserted.get(name));
			return;
		}
		if (name.equals(PREFIX)) {
			converted.syntax(PREFIX_REFERENCE);
			return;
		}
		if (text.getDates().contains(name)) {
			converted.syntax("{" + renamed + ", date, " + pattern + "}");
			return;
		}
		if (known.contains(renamed)) {
			converted.syntax("{" + renamed + "}");
			return;
		}

		converted.words("{" + name + "}");
		unknown.add("{" + name + "} is shown as it is written");
	}
}
