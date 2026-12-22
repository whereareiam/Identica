package me.whereareiam.identica.common.config.migration.text.convert;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes the clicks out of a text that Identica adds itself now: those that run its own commands and those that need a
 * placeholder. The words of a click that became a button are replaced with the button's placeholder. Any other click,
 * such as one that opens a website, stays.
 */
@RequiredArgsConstructor
final class Clicks {
	private static final Pattern TAG = Pattern.compile("<click:(\\w+):((?:'[^']*'|\"[^\"]*\"|[^'\">])*)>|</click>");
	private static final Pattern OWN = Pattern.compile("^['\"]?/?identica\\b.*", Pattern.DOTALL);

	private final @NotNull Map<String, EarlierText.Button> buttons;

	/** The words of each button the text had, by its placeholder. */
	@Getter
	private final Map<String, String> words = new LinkedHashMap<>();
	/** Whether a click was taken out that did not become a button. */
	@Getter
	private boolean removed;

	private final StringBuilder text = new StringBuilder();
	private final Deque<Open> open = new ArrayDeque<>();

	/**
	 * Takes the clicks out.
	 *
	 * @param earlier the earlier text
	 * @return the text without them, {@code {<placeholder>}} in place of each button
	 */
	@NotNull String remove(@NotNull String earlier) {
		Matcher tags = TAG.matcher(earlier);
		int position = 0;
		while (tags.find()) {
			text.append(earlier, position, tags.start());
			position = tags.end();
			if (tags.group(1) == null) close(tags.group());
			else open(tags.group(), tags.group(2));
		}
		text.append(earlier.substring(position));
		while (!open.isEmpty()) closeButton(open.pop(), lineEnd());

		return text.toString();
	}

	private void open(String tag, String argument) {
		Optional<String> button = buttons.entrySet().stream()
				.filter(entry -> argument.contains(entry.getValue().getClick()) && !words.containsKey(entry.getKey()))
				.map(Map.Entry::getKey)
				.findFirst();
		boolean kept = button.isEmpty() && !OWN.matcher(argument).matches() && !argument.contains("{");
		if (kept) text.append(tag);
		if (!kept && button.isEmpty()) removed = true;

		open.push(new Open(kept, button.orElse(null), text.length()));
	}

	private void close(String tag) {
		Open closed = open.isEmpty() ? new Open(true, null, text.length()) : open.pop();
		if (closed.kept) text.append(tag);
		closeButton(closed, text.length());
	}

	private void closeButton(Open closed, int end) {
		if (closed.button == null) return;

		int last = Math.max(closed.start, end);
		words.put(closed.button, text.substring(closed.start, last));
		text.replace(closed.start, last, "{" + closed.button + "}");
	}

	// A click nobody closed reaches to the end of its line, as the line's own words do.
	private int lineEnd() {
		int start = open.isEmpty() ? 0 : open.peek().start;
		int end = text.indexOf("\n", start);

		return end < 0 ? text.length() : end;
	}

	@RequiredArgsConstructor
	private static final class Open {
		private final boolean kept;
		private final String button;
		private final int start;
	}
}
