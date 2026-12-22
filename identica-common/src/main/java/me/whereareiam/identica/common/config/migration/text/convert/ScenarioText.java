package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Joins the texts registration, migration and authentication each had into the one they share now, which selects
 * its words by scenario where they differ.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ScenarioText {
	/**
	 * Joins the texts, line by line when each has as many lines as the others.
	 *
	 * @param texts the converted text of each scenario, by the value the text selects it with
	 * @return the one text
	 */
	public static @NotNull String join(@NotNull Map<String, String> texts) {
		Map<String, List<String>> lines = new LinkedHashMap<>();
		texts.forEach((scenario, text) -> lines.put(scenario, List.of(text.split("\n", -1))));
		if (lines.values().stream().map(List::size).distinct().count() > 1) return select(texts);

		int count = lines.values().iterator().next().size();
		List<String> joined = new ArrayList<>();
		for (int index = 0; index < count; index++) {
			Map<String, String> line = new LinkedHashMap<>();
			for (Map.Entry<String, List<String>> scenario : lines.entrySet())
				line.put(scenario.getKey(), scenario.getValue().get(index));
			joined.add(select(line));
		}

		return String.join("\n", joined);
	}

	private static String select(Map<String, String> texts) {
		if (new HashSet<>(texts.values()).size() == 1) return texts.values().iterator().next();

		StringBuilder select = new StringBuilder("{scenario, select,");
		texts.forEach((scenario, text) -> select.append(' ').append(scenario).append(" {").append(text).append('}'));

		return select.append('}').toString();
	}
}
