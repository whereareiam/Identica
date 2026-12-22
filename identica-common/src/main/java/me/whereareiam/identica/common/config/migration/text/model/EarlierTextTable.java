package me.whereareiam.identica.common.config.migration.text.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.configura.Config;
import me.whereareiam.identica.text.EarlierTexts;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the texts of earlier documents are now. An address names a value of a document as
 * {@code <document>:<JSON pointer>}, the document without its extension; see {@link EarlierTexts}.
 */
@Getter
@Setter
public class EarlierTextTable {
	private @NotNull Set<String> documents = new LinkedHashSet<>();
	/** Whether the first and the last line the disconnect screens share are texts of these documents. */
	private boolean screens;
	/** Addresses of the pattern times were written in. */
	private @NotNull List<String> dateTime = new ArrayList<>();
	private @NotNull List<EarlierText> texts = new ArrayList<>();
	private @NotNull Map<String, String> moved = new LinkedHashMap<>();
	private @NotNull Set<String> gone = new LinkedHashSet<>();
	private @NotNull Map<String, List<JsonNode>> defaults = new LinkedHashMap<>();

	/**
	 * Reads the tables of the owners of one folder as one.
	 *
	 * @param owners the owners' earlier texts
	 * @return what the tables say together
	 */
	public static @NotNull EarlierTextTable of(@NotNull Collection<EarlierTexts> owners) {
		EarlierTextTable all = new EarlierTextTable();
		for (EarlierTexts owner : owners) all.add(read(owner));

		return all;
	}

	/**
	 * Lists the addresses that have a new place.
	 *
	 * @return the addresses of texts, of labels, of moved settings and of the pattern for times
	 */
	public @NotNull Set<String> placed() {
		Set<String> addresses = new LinkedHashSet<>(moved.keySet());
		addresses.addAll(dateTime);
		texts.forEach(text -> addresses.addAll(text.addresses()));

		return addresses;
	}

	private void add(EarlierTextTable owner) {
		documents.addAll(owner.documents);
		screens |= owner.screens;
		dateTime.addAll(owner.dateTime);
		texts.addAll(owner.texts);
		moved.putAll(owner.moved);
		gone.addAll(owner.gone);
		defaults.putAll(owner.defaults);
	}

	private static EarlierTextTable read(EarlierTexts owner) {
		try (InputStream table = owner.open()) {
			return Config.json().mapper().readValue(table, EarlierTextTable.class);
		} catch (IOException failure) {
			throw new UncheckedIOException("Cannot read the earlier texts beside " + owner.getAnchor().getName(), failure);
		}
	}
}
