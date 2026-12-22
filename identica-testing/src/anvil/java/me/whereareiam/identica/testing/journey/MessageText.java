package me.whereareiam.identica.testing.journey;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A message as the player reads it: without formatting, blank lines and lines that only hold a value the journey does
 * not know. Such a value matches any text.
 */
final class MessageText {
	/** Characters no text uses, around the name of a value the journey does not know. */
	private static final char OPEN = '\uE000';
	private static final char CLOSE = '\uE001';
	private static final Pattern ANY = Pattern.compile(OPEN + "([^" + CLOSE + "]+)" + CLOSE);

	private final List<String> lines;
	/** Every line with text, including lines that only hold a value the journey does not know. */
	private final List<String> template;

	/**
	 * @param worded the lines of the message, without formatting
	 */
	MessageText(List<String> worded) {
		template = worded.stream().map(String::strip).filter(line -> !line.isEmpty()).toList();
		lines = template.stream().filter(line -> !ANY.matcher(line).replaceAll("").isBlank()).toList();
		if (lines.isEmpty()) throw new IllegalArgumentException("Message has no text: " + worded);
	}

	/**
	 * Returns the text that stands for a value the journey does not know.
	 *
	 * @param name name to read the value by
	 */
	static String any(String name) {
		return OPEN + name + CLOSE;
	}

	/**
	 * Returns whether a received text contains every line of this message.
	 */
	boolean in(String received) {
		return lines.stream().allMatch(line -> pattern(line).matcher(received).find());
	}

	/**
	 * Returns what a value the journey did not know holds in a received text that contains this message, as the player
	 * reads it. The value may stand on a line of its own and span several lines, as a list the message hands out does.
	 * A value that ends the message reaches to the end of its line, or of the received text when it has a line of its own.
	 *
	 * @param received text containing this message
	 * @param name name of the value
	 */
	String value(String received, String name) {
		String target = any(name);
		if (template.stream().noneMatch(line -> line.contains(target)))
			throw new IllegalArgumentException("Message " + this + " has no unknown value " + name);

		StringBuilder expression = new StringBuilder();
		boolean captured = false;
		for (String line : template) {
			if (!expression.isEmpty()) expression.append("\\s*\\n\\s*");
			Matcher values = ANY.matcher(line);
			int start = 0;
			while (values.find()) {
				expression.append(Pattern.quote(line.substring(start, values.start())));
				boolean value = !captured && values.group().equals(target);
				expression.append(value ? "(?<value>[\\s\\S]+?)" : "[\\s\\S]*?");
				captured |= value;
				start = values.end();
			}
			expression.append(Pattern.quote(line.substring(start)));
		}
		expression.append(ending(template.getLast()));

		Matcher matcher = Pattern.compile(expression.toString()).matcher(received);
		if (!matcher.find())
			throw new IllegalStateException("Message " + this + " is not in: " + received);

		return matcher.group("value").strip();
	}

	/**
	 * Returns the longest text between unknown values, to recognize the message in single-line output such as a
	 * console.
	 */
	String signature() {
		return lines.stream()
				.flatMap(line -> Arrays.stream(ANY.split(line)))
				.map(String::strip)
				.max(Comparator.comparingInt(String::length))
				.orElseThrow(() -> new IllegalStateException("Message has no text: " + this));
	}

	@Override
	public String toString() {
		return ANY.matcher(template.toString()).replaceAll("{$1}");
	}

	/**
	 * Returns what follows a message whose last line is given: without it, a value that ends the message would match
	 * its first character only.
	 */
	private static String ending(String last) {
		if (!last.endsWith(String.valueOf(CLOSE))) return "";

		return ANY.matcher(last).replaceAll("").isBlank() ? "\\s*\\z" : "(?=\\s*(?:\\n|\\z))";
	}

	private static Pattern pattern(String line) {
		StringBuilder expression = new StringBuilder();
		for (String literal : ANY.split(line, -1)) {
			if (!expression.isEmpty()) expression.append(".*");
			expression.append(Pattern.quote(literal));
		}

		return Pattern.compile(expression.toString());
	}
}
