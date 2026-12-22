package me.whereareiam.identica.common.config.migration.text;

import com.fasterxml.jackson.core.JsonPointer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Config;
import me.whereareiam.identica.common.config.migration.text.source.EarlierDocuments;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The English language files of a folder. One that is not there yet is written complete, with the defaults the jars
 * ship, once a text in it differs from them.
 */
@RequiredArgsConstructor
final class LanguageFiles {
	private static final String LANGUAGE = "en/";
	private static final String SHIPPED = "META-INF/semantica/" + LANGUAGE;
	private static final String FOLDER = "languages/" + LANGUAGE;

	private final @NotNull ConfigContext files;
	/** Extension of the files, with its dot. */
	private final @NotNull String extension;
	private final @NotNull Collection<EarlierTexts> owners;

	private final Map<String, ObjectNode> defaults = new HashMap<>();

	/**
	 * Returns the default of a text.
	 *
	 * @param file path of the language file, without extension
	 * @param key  the text's key in the file
	 * @return the default as the file holds it, its lines separated by line breaks
	 */
	@NotNull String shipped(@NotNull String file, @NotNull String key) {
		JsonNode text = defaults(file).at(pointer(key));
		if (text.isMissingNode()) throw new IllegalStateException("The language file " + file + " has no text " + key);

		return EarlierDocuments.joined(text);
	}

	/**
	 * Returns a text as readers see it now.
	 *
	 * @param file path of the language file, without extension
	 * @param key  the text's key in the file
	 * @return the text of the folder's file, or the default without one
	 */
	@NotNull String current(@NotNull String file, @NotNull String key) {
		String path = FOLDER + file + extension;
		JsonNode text = files.exists(path) ? files.document(path).at(pointer(key)) : JsonNodeFactory.instance.missingNode();

		return text.isMissingNode() ? shipped(file, key) : EarlierDocuments.joined(text);
	}

	/**
	 * Writes a text, unless the folder's file already holds one of its own.
	 *
	 * @param file path of the language file, without extension
	 * @param key  the text's key in the file
	 * @param text the text, its lines separated by line breaks
	 * @return whether the file holds the text now
	 */
	boolean put(@NotNull String file, @NotNull String key, @NotNull String text) {
		String current = current(file, key);
		if (current.equals(text)) return true;
		if (!current.equals(shipped(file, key))) return false;

		String path = FOLDER + file + extension;
		if (!files.exists(path)) files.document(path).setAll(defaults(file).deepCopy());
		files.put(path, pointer(key).toString(), node(text));

		return true;
	}

	private ObjectNode defaults(String file) {
		return defaults.computeIfAbsent(file, this::load);
	}

	private ObjectNode load(String file) {
		String resource = SHIPPED + file + ".json";
		try (InputStream shipped = owners.stream()
				.map(owner -> owner.getAnchor().getClassLoader().getResourceAsStream(resource))
				.filter(Objects::nonNull)
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No jar ships the language file " + file))) {
			return (ObjectNode) Config.json().mapper().readTree(shipped);
		} catch (IOException failure) {
			throw new UncheckedIOException("Cannot read the default texts of " + file, failure);
		}
	}

	private static JsonPointer pointer(String key) {
		return JsonPointer.compile("/" + key.replace('.', '/'));
	}

	private static JsonNode node(String text) {
		if (!text.contains("\n")) return TextNode.valueOf(text);

		ArrayNode lines = JsonNodeFactory.instance.arrayNode();
		for (String line : text.split("\n", -1)) lines.add(line);

		return lines;
	}
}
