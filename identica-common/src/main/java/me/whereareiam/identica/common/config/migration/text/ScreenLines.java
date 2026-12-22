package me.whereareiam.identica.common.config.migration.text;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.convert.SharedLines;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.identica.common.config.migration.text.source.EarlierDocuments;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the first and the last line of the earlier disconnect screens. Each screen held both lines itself, so an admin
 * who wanted others changed them in every screen; a line that all screens changed alike becomes the shared one.
 */
@RequiredArgsConstructor
final class ScreenLines {
	static final String FILE = "general";
	static final String HEADER = "header";
	static final String FOOTER = "footer";

	private final @NotNull EarlierTextTable table;
	private final @NotNull EarlierDocuments documents;
	private final @NotNull LanguageFiles languages;

	/**
	 * Returns the lines every earlier screen had by default.
	 *
	 * @return the default lines
	 */
	@NotNull SharedLines shipped() {
		return new SharedLines(languages.shipped(FILE, HEADER), languages.shipped(FILE, FOOTER));
	}

	/**
	 * Returns the lines the screens of this installation share.
	 *
	 * @return the lines, changed where all screens changed them alike
	 */
	@NotNull SharedLines find() {
		SharedLines current = new SharedLines(languages.current(FILE, HEADER), languages.current(FILE, FOOTER));
		if (!table.isScreens()) return current;

		SharedLines shipped = shipped();
		List<List<String>> screens = table.getTexts().stream()
				.map(EarlierText::addresses)
				.flatMap(Collection::stream)
				.distinct()
				.filter(address -> !documents.at(address).isMissingNode() && isScreen(address, shipped))
				.map(documents::text)
				.filter(text -> text.contains("\n"))
				.map(text -> List.of(text.split("\n", -1)))
				.toList();

		return new SharedLines(
				common(screens.stream().map(List::getFirst).toList(), shipped.getHeader(), current.getHeader()),
				common(screens.stream().map(List::getLast).toList(), shipped.getFooter(), current.getFooter())
		);
	}

	/**
	 * Names the default each changed line stands for.
	 *
	 * @return the defaults by the lines that replaced them
	 */
	@NotNull Map<String, String> changed() {
		SharedLines shipped = shipped();
		SharedLines shared = find();
		Map<String, String> changed = new HashMap<>();
		changed.put(shared.getFooter(), shipped.getFooter());
		changed.put(shared.getHeader(), shipped.getHeader());

		return changed;
	}

	private boolean isScreen(String address, SharedLines shipped) {
		return table.getDefaults().get(address).stream()
				.map(EarlierDocuments::joined)
				.anyMatch(text -> text.startsWith(shipped.getHeader() + "\n") && text.endsWith("\n" + shipped.getFooter()));
	}

	// A line the language file already holds wins, and the screens then keep the one they had.
	private static String common(List<String> lines, String shipped, String current) {
		boolean alike = lines.stream().distinct().count() == 1;

		return alike && !lines.getFirst().isBlank() && current.equals(shipped) ? lines.getFirst() : current;
	}
}
