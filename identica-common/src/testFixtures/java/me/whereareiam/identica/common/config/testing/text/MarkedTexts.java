package me.whereareiam.identica.common.config.testing.text;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.common.config.testing.DataDirectory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Edits every text of a document, each with a number of its own, and finds out after an upgrade where each one went:
 * into a file Identica reads, into the console's list of what was left out, or nowhere.
 */
@RequiredArgsConstructor
public final class MarkedTexts {
	private static final Pattern LEFT_OUT = Pattern.compile("need a look: (.*)\\. You find them as they were in (.*)$");
	private static final Pattern PLACE = Pattern.compile("(/[^ ]*)(?: \\((.*)\\))?");

	private final DataDirectory directory;
	/** The address each number was written to. */
	private final Map<Integer, String> marks = new TreeMap<>();

	/**
	 * Edits every text of a document.
	 *
	 * @param document the document, without its extension
	 */
	public void mark(String document) {
		ObjectNode tree = directory.tree(document);
		mark(document + ":", tree);

		directory.write(document, new String(directory.getConfigura().writeNodeBytes(tree), StandardCharsets.UTF_8));
	}

	/**
	 * Lists the texts that are neither in a file Identica reads nor named in the console.
	 *
	 * @param warnings the console's warnings
	 * @return the addresses they had
	 */
	public List<String> lost(List<String> warnings) {
		String files = String.join("\n", directory.files().values());
		String named = warnings.stream().map(this::named).collect(Collectors.joining("\n"));

		return marks.entrySet().stream()
				.filter(mark -> !files.contains(text(mark.getKey())) && !named.contains(text(mark.getKey())))
				.map(Map.Entry::getValue)
				.toList();
	}

	private void mark(String address, ObjectNode object) {
		for (Map.Entry<String, JsonNode> field : object.properties()) {
			String place = address + "/" + field.getKey();
			if (field.getValue() instanceof ObjectNode nested) mark(place, nested);
			if (field.getValue() instanceof TextNode text) field.setValue(TextNode.valueOf(text.asText() + next(place)));
			if (field.getValue() instanceof ArrayNode lines && !lines.isEmpty()) markLines(place, lines);
		}
	}

	// The line in the middle, so that the lines around it stay those every screen shares.
	private void markLines(String address, ArrayNode lines) {
		int middle = lines.size() / 2;
		lines.set(middle, TextNode.valueOf(lines.get(middle).asText() + next(address)));
	}

	private String next(String address) {
		int number = marks.size() + 1;
		marks.put(number, address);

		return text(number);
	}

	private static String text(int number) {
		return " <edited" + number + ">";
	}

	/** Returns the texts a warning names, read from the file it names. */
	private String named(String warning) {
		Matcher leftOut = LEFT_OUT.matcher(warning);
		if (!leftOut.find()) return "";

		Configura configura = directory.getConfigura();
		JsonNode backup = configura.readNode(Path.of(leftOut.group(2)));
		StringBuilder texts = new StringBuilder();
		for (String place : leftOut.group(1).split(", (?=/)")) {
			Matcher parts = PLACE.matcher(place);
			if (!parts.matches()) throw new AssertionError("Not a place: " + place);

			boolean whole = parts.group(2) == null || parts.group(2).startsWith("without what follows");
			texts.append(whole ? content(backup.at(parts.group(1))) : parts.group(2)).append('\n');
		}

		return texts.toString();
	}

	private static String content(JsonNode value) {
		if (value.isMissingNode()) throw new AssertionError("The backup does not hold a text the console names");

		return value.isArray() ? String.join("\n", value.valueStream().map(JsonNode::asText).toList()) : value.asText();
	}
}
