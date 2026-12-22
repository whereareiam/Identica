package me.whereareiam.identica.common.config.migration.text.model;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One text of a language file and the earlier texts it takes the place of.
 */
@Getter
@Setter
public class EarlierText {
	/** Path of the language file in its language's folder, without extension. */
	private @NotNull String file;
	/** Key of the text in the file, its segments separated by dots. */
	private @NotNull String key;
	/** Addresses of the earlier texts, of which the first edited one is taken. */
	private @NotNull List<String> from = new ArrayList<>();
	/** Address of the earlier text of each scenario, by the value the new text selects it with. */
	private @NotNull Map<String, String> scenarios = new LinkedHashMap<>();
	/** Placeholders the text may use besides those of its default. */
	private @NotNull Set<String> arguments = new LinkedHashSet<>();
	/** New names of earlier placeholders. */
	private @NotNull Map<String, String> rename = new LinkedHashMap<>();
	/** What is written in place of earlier placeholders; {@code %name%} in it is one of the labels. */
	private @NotNull Map<String, String> insert = new LinkedHashMap<>();
	/** Addresses of the earlier texts that were shown in place of a placeholder. */
	private @NotNull Map<String, String> labels = new LinkedHashMap<>();
	/** Placeholders that are times, which the text formats itself now. */
	private @NotNull Set<String> dates = new LinkedHashSet<>();
	/** The clickable words that became texts of their own, by their new placeholder. */
	private @NotNull Map<String, Button> buttons = new LinkedHashMap<>();
	/** The placeholder whose line ended the part of the earlier text this one is. */
	private @Nullable String until;

	/**
	 * Lists the addresses of every earlier text this one is made of.
	 *
	 * @return the addresses
	 */
	public @NotNull Set<String> addresses() {
		Set<String> addresses = new LinkedHashSet<>(from);
		addresses.addAll(scenarios.values());
		addresses.addAll(labels.values());

		return addresses;
	}

	/**
	 * A clickable word of an earlier text that became a text of its own.
	 */
	@Getter
	@Setter
	public static class Button {
		/** What the argument of its click contains. */
		private @NotNull String click;
		/** Path of its language file, without extension. */
		private @NotNull String file;
		/** Its key in the file. */
		private @NotNull String key;
		/** Its earlier default. */
		private @NotNull String text;
	}
}
