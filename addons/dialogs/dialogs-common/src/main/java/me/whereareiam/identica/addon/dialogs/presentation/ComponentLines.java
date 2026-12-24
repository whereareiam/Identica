package me.whereareiam.identica.addon.dialogs.presentation;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits a worded text into its lines, each with the styles it has in the text. A dialog shows each line of its body as
 * a text of its own, so one without words, such as {@code {error}} on the first ask, takes no space.
 */
final class ComponentLines {
	private final List<Component> lines = new ArrayList<>();
	private Component line = Component.empty();
	private boolean written;

	/**
	 * Splits a text.
	 *
	 * @param text the text
	 * @return its lines that have words, in order
	 */
	static @NotNull List<Component> of(@NotNull Component text) {
		ComponentLines split = new ComponentLines();
		split.append(text, Style.empty());
		split.end();

		return List.copyOf(split.lines);
	}

	private void append(Component part, Style inherited) {
		Style style = part.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
		if (part instanceof TextComponent text) words(text.content(), style);
		else add(part.children(List.of()).style(style));

		part.children().forEach(child -> append(child, style));
	}

	private void words(String content, Style style) {
		String[] parts = content.split("\n", -1);
		for (int index = 0; index < parts.length; index++) {
			if (index > 0) end();
			if (!parts[index].isEmpty()) add(Component.text(parts[index], style));
		}
	}

	private void add(Component part) {
		line = line.append(part);
		written = true;
	}

	private void end() {
		if (written) lines.add(line);
		line = Component.empty();
		written = false;
	}
}
