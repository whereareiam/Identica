package me.whereareiam.identica.addon.dialogs.config.document;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * One value or a list of them, as an administrator likes: {@code host: play.example.net} or
 * {@code host: [play.example.net, event.example.net]}.
 */
@Value
public class OneOrSeveral {
	@NotNull List<String> values;

	private OneOrSeveral(List<String> values) {
		this.values = List.copyOf(values);
	}

	/**
	 * Reads one value.
	 *
	 * @param value the value
	 * @return the value alone
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull OneOrSeveral of(@NotNull String value) {
		return new OneOrSeveral(List.of(value));
	}

	/**
	 * Reads a list.
	 *
	 * @param values the values
	 * @return the values
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull OneOrSeveral of(@NotNull List<String> values) {
		return new OneOrSeveral(values);
	}

	/**
	 * Returns how it is written: one value alone, several as a list.
	 *
	 * @return the value or the list
	 */
	@JsonValue
	public @NotNull JsonNode written() {
		if (values.size() == 1) return TextNode.valueOf(values.getFirst());

		ArrayNode list = JsonNodeFactory.instance.arrayNode();
		values.forEach(list::add);

		return list;
	}
}
