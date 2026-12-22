package me.whereareiam.identica.common.config.migration.text;

import lombok.Getter;
import me.whereareiam.identica.common.config.migration.text.convert.Converted;
import me.whereareiam.identica.common.config.migration.text.convert.ScenarioText;
import me.whereareiam.identica.common.config.migration.text.convert.SharedLines;
import me.whereareiam.identica.common.config.migration.text.convert.TextConverter;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.identica.common.config.migration.text.source.EarlierDates;
import me.whereareiam.identica.common.config.migration.text.source.EarlierDocuments;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * Carries the edited texts of the earlier documents into the language files, each to the place its table names.
 */
final class TextCarrier {
	private final EarlierTextTable table;
	private final EarlierDocuments documents;
	private final LanguageFiles languages;
	/** Takes what was not carried over: a text's address and, for a part of a text, what the part is. */
	private final BiConsumer<String, String> leftOut;
	private final EarlierDates dates;
	private final SharedLines lines;
	private final TextConverter converter;
	private final TextConverter untouched;

	/** The edited texts that are in a language file now, as the earlier documents held them. */
	@Getter
	private final Set<String> carried = new HashSet<>();

	TextCarrier(
			@NotNull EarlierTextTable table,
			@NotNull EarlierDocuments documents,
			@NotNull LanguageFiles languages,
			@NotNull ScreenLines screens,
			@NotNull BiConsumer<String, String> leftOut
	) {
		this.table = table;
		this.documents = documents;
		this.languages = languages;
		this.leftOut = leftOut;
		this.dates = new EarlierDates(table, documents);
		this.lines = screens.find();
		this.converter = new TextConverter(lines, dates.pattern());
		this.untouched = new TextConverter(screens.shipped(), dates.pattern());
	}

	/**
	 * Carries every edited text over.
	 */
	void carry() {
		dates.invalid().ifPresent(address -> leftOut.accept(address, ""));
		if (table.isScreens()) {
			languages.put(ScreenLines.FILE, ScreenLines.HEADER, converter.words(lines.getHeader()));
			languages.put(ScreenLines.FILE, ScreenLines.FOOTER, converter.words(lines.getFooter()));
		}

		for (EarlierText text : table.getTexts()) {
			if (text.getScenarios().isEmpty()) alternatives(text);
			else scenarios(text);
		}
	}

	/** Takes the first edited one of the texts that became one, and names the others when they say something else. */
	private void alternatives(EarlierText text) {
		List<String> edited = text.getFrom().stream().filter(documents::isEdited).toList();
		if (edited.isEmpty()) {
			unedited(text);
			return;
		}

		String first = convert(text, edited.getFirst());
		put(text, Stream.concat(Stream.of(edited.getFirst()), text.getLabels().values().stream()), first);
		for (String other : edited.subList(1, edited.size()))
			if (!carried.contains(documents.text(other)) && !convert(text, other).equals(first)) leftOut.accept(other, "");
	}

	/** A text nobody edited still changes with the labels and the pattern of the times in it. */
	private void unedited(EarlierText text) {
		String address = text.getFrom().getFirst();
		if (text.getLabels().values().stream().anyMatch(documents::isEdited)) put(text, text.getLabels().values().stream(), convert(text, address));
		if (!text.getDates().isEmpty()) put(text, Stream.empty(), converter.dated(shipped(text)));
	}

	private void scenarios(EarlierText text) {
		if (text.getScenarios().values().stream().noneMatch(documents::isEdited)) return;

		Map<String, String> texts = new LinkedHashMap<>();
		Map<String, String> defaults = new LinkedHashMap<>();
		text.getScenarios().forEach((scenario, address) -> {
			String earlier = EarlierDocuments.joined(table.getDefaults().get(address).getFirst());
			String unedited = earlier.isEmpty() ? shipped(text) : untouched.convert(text, earlier, shipped(text), false, Map.of()).getText();
			defaults.put(scenario, unedited);
			texts.put(scenario, documents.isEdited(address) ? convert(text, address) : unedited);
		});

		String joined = ScenarioText.join(texts);
		// An edit that only writes a default another way leaves the text as it is.
		String kept = joined.equals(ScenarioText.join(defaults)) ? languages.current(text.getFile(), text.getKey()) : joined;
		put(text, text.getScenarios().values().stream(), kept);
	}

	private String convert(EarlierText text, String address) {
		boolean clickable = table.getDefaults().get(address).stream()
				.map(EarlierDocuments::joined)
				.anyMatch(earlier -> earlier.contains("<click:"));
		Map<String, String> labels = new LinkedHashMap<>();
		text.getLabels().forEach((name, label) -> labels.put(name, documents.text(label)));

		Converted converted = converter.convert(text, documents.text(address), shipped(text), clickable, labels);
		converted.getLost().forEach(part -> leftOut.accept(address, part));
		converted.getButtons().forEach((name, words) -> button(text.getButtons().get(name), words, address));

		return converted.getText();
	}

	private void button(EarlierText.Button button, String words, String address) {
		if (words.equals(button.getText())) return;
		if (!languages.put(button.getFile(), button.getKey(), converter.words(words))) leftOut.accept(address, "without the button " + words);
	}

	/** Writes a text, or names the edited ones it was made of when the language file holds another already. */
	private void put(EarlierText text, Stream<String> sources, String converted) {
		boolean written = languages.put(text.getFile(), text.getKey(), converted);
		sources.filter(documents::isEdited).forEach(address -> {
			if (written) carried.add(documents.text(address));
			else leftOut.accept(address, "");
		});
	}

	private String shipped(EarlierText text) {
		return languages.shipped(text.getFile(), text.getKey());
	}
}
