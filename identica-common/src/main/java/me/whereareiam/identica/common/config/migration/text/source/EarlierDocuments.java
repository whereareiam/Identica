package me.whereareiam.identica.common.config.migration.text.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import me.whereareiam.strata.adapter.configura.StrataFeature;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * The documents that held an owner's texts before its language files, compared with every default they had.
 */
@RequiredArgsConstructor
public final class EarlierDocuments {
	private final @NotNull ConfigContext files;
	/** Extension of the documents, with its dot. */
	private final @NotNull String extension;
	private final @NotNull EarlierTextTable table;
	/** Lines that became texts of their own, with the default each one stood for. */
	private final @NotNull Map<String, String> sharedLines;

	/**
	 * Looks at the same documents with lines that are texts of their own now, so that a text in which nothing else
	 * was changed counts as a default.
	 *
	 * @param lines the lines, with the default each one stands for
	 * @return the documents
	 */
	public @NotNull EarlierDocuments sharing(@NotNull Map<String, String> lines) {
		return new EarlierDocuments(files, extension, table, lines);
	}

	/**
	 * Returns the text of a value, its lines separated by line breaks.
	 *
	 * @param value a text or a list of lines
	 * @return the text
	 */
	public static @NotNull String joined(@NotNull JsonNode value) {
		if (!value.isArray()) return value.asText();

		return StreamSupport.stream(value.spliterator(), false).map(JsonNode::asText).collect(Collectors.joining("\n"));
	}

	/**
	 * Lists the documents that are there.
	 *
	 * @return the documents, without extension
	 */
	public @NotNull List<String> present() {
		return table.getDocuments().stream().filter(document -> files.exists(document + extension)).toList();
	}

	/**
	 * Returns a value.
	 *
	 * @param address the value's address
	 * @return the value, missing when the document or the value is not there or it is empty
	 */
	public @NotNull JsonNode at(@NotNull String address) {
		String file = document(address) + extension;

		JsonNode value = files.exists(file) ? files.document(file).at(pointer(address)) : MissingNode.getInstance();

		return value.isNull() ? MissingNode.getInstance() : value;
	}

	/**
	 * Returns a text, or the newest default it had when the document does not hold it.
	 *
	 * @param address the text's address
	 * @return the text, its lines separated by line breaks
	 */
	public @NotNull String text(@NotNull String address) {
		JsonNode value = at(address);

		return joined(value.isMissingNode() ? table.getDefaults().get(address).getFirst() : value);
	}

	/**
	 * Tells whether a document holds something else than a default.
	 *
	 * @param address the value's address
	 * @return whether an admin changed it
	 */
	public boolean isEdited(@NotNull String address) {
		return isEdited(address, at(address));
	}

	/**
	 * Tells whether a value is something else than a default of an address.
	 *
	 * @param address the address
	 * @param value   what an installation holds there
	 * @return whether an admin changed it
	 */
	public boolean isEdited(@NotNull String address, @NotNull JsonNode value) {
		if (value.isMissingNode() || value.isNull() || value.isContainerNode() && !value.isArray()) return false;

		String text = Arrays.stream(joined(value).split("\n", -1))
				.map(line -> sharedLines.getOrDefault(line, line))
				.collect(Collectors.joining("\n"));

		return table.getDefaults().getOrDefault(address, List.of()).stream().noneMatch(earlier -> joined(earlier).equals(text));
	}

	/**
	 * Lists every value of the documents that are there.
	 *
	 * @return the values by address
	 */
	public @NotNull Map<String, JsonNode> values() {
		Map<String, JsonNode> values = new LinkedHashMap<>();
		for (String document : present()) collect(document + ":", files.document(document + extension), values);

		return values;
	}

	/**
	 * Moves a setting to a document that is there and does not hold it yet.
	 *
	 * @param address the setting's address
	 * @param target  its new address
	 * @return whether the setting is at its new address
	 */
	public boolean move(@NotNull String address, @NotNull String target) {
		String file = document(target) + extension;
		if (!files.exists(file) || !at(target).isMissingNode()) return false;

		files.put(file, pointer(target), at(address));
		return true;
	}

	/**
	 * Deletes the documents.
	 */
	public void delete() {
		new ArrayList<>(present()).forEach(document -> files.delete(document + extension));
	}

	/** Returns the document an address names, without extension. */
	public static @NotNull String document(@NotNull String address) {
		return address.substring(0, address.indexOf(':'));
	}

	/** Returns the place in its document an address names. */
	public static @NotNull String pointer(@NotNull String address) {
		return address.substring(address.indexOf(':') + 1);
	}

	private static void collect(String address, JsonNode node, Map<String, JsonNode> values) {
		if (!node.isObject()) {
			values.put(address, node);
			return;
		}

		for (Map.Entry<String, JsonNode> field : node.properties()) {
			if (field.getKey().equals(StrataFeature.VERSION_KEY)) continue;

			String key = field.getKey().replace("~", "~0").replace("/", "~1");
			collect(address + "/" + key, field.getValue(), values);
		}
	}
}
