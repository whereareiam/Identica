package me.whereareiam.identica.common.config.migration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import me.whereareiam.strata.MigrationAction;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Rewrites {@code commands.help} and {@code commands.pagination} of the messages document for Commandant 2's help,
 * which is built from translatable texts. The help's {@code format} becomes its {@code title}, the lines above
 * {@code {commands}}; {@code commandFormat} becomes {@code command}, {@code noCommands} {@code empty}, and
 * {@code argumentFormat}'s two templates {@code argument} and {@code optionalArgument}, whose placeholder is
 * {@code {name}} instead of {@code {argument}}. The page line's {@code format} becomes {@code line}, its arrows
 * {@code previous} and {@code next}, which open their page themselves: their click tags are dropped and
 * {@code {previousPage}} and {@code {nextPage}} become {@code {page}}; its three switches are renamed. The texts that
 * are still the defaults become the new defaults. The list of sessions shows its page line under it, so
 * {@code {pagination}} leaves its body.
 */
@RequiredArgsConstructor
final class HelpTextsMigration implements MigrationAction<ConfigContext> {
	static final int VERSION = 11;
	static final String NAME = "help-texts";

	private static final String MESSAGES = "messages";
	private static final String SESSIONS_BODY = "/commands/admin/sessions/listing/body";
	private static final Pattern CLICK = Pattern.compile("</?click(:[^>]*)?>");
	private static final List<String> FORMAT = List.of(
			" ",
			" <green><bold>Identica</bold> <white>Command help",
			" ",
			"{commands}",
			"{pagination}"
	);
	private static final List<String> TITLE = List.of(
			" ",
			" <green><bold>{host}</bold> <white>Command help",
			" "
	);
	private static final List<Map.Entry<String, Map.Entry<String, String>>> ARROWS = List.of(
			Map.entry("previous", Map.entry("previousTagFormat", "{previousPage}")),
			Map.entry("next", Map.entry("nextTagFormat", "{nextPage}"))
	);
	private static final Map<String, String> ARROW_DEFAULTS = Map.of(
			"<red><click:run_command:/identica help {previousPage}>«</red> ", "<red>«</red> ",
			" <green><click:run_command:/identica help {nextPage}>»</green>", " <green>»</green>"
	);
	private static final List<Map.Entry<String, String>> SWITCHES = List.of(
			Map.entry("showPaginationIfOnePage", "showIfOnePage"),
			Map.entry("showPreviousEvenIfFirst", "showPreviousOnFirst"),
			Map.entry("showNextEvenIfLast", "showNextOnLast")
	);

	/** Extension of the documents, with its dot. */
	private final @NotNull String extension;

	@Override
	public void apply(@NotNull ConfigContext files) {
		String messages = MESSAGES + extension;
		if (!files.exists(messages)) return;

		JsonNode document = files.document(messages);
		if (document.at("/commands/help") instanceof ObjectNode help) migrateHelp(help);
		if (document.at("/commands/pagination") instanceof ObjectNode pagination) migratePagination(pagination);
		if (document.at(SESSIONS_BODY) instanceof ArrayNode body) dropPagination(body);
	}

	private static void migrateHelp(@NotNull ObjectNode help) {
		JsonNode format = help.remove("format");
		if (format instanceof ArrayNode lines && !help.has("title")) help.set("title", title(lines));
		move(help, "commandFormat", "command");
		move(help, "noCommands", "empty");

		JsonNode arguments = help.remove("argumentFormat");
		if (arguments instanceof ObjectNode templates)
			for (String name : List.of("argument", "optionalArgument"))
				if (templates.get(name) instanceof TextNode template && !help.has(name))
					help.put(name, template.asText().replace("{argument}", "{name}"));
	}

	// The lines above the commands; the defaults' heading names Identica through {host}.
	private static @NotNull ArrayNode title(@NotNull ArrayNode format) {
		ArrayNode title = JsonNodeFactory.instance.arrayNode();
		List<String> lines = new ArrayList<>();
		format.forEach(line -> lines.add(line.asText()));
		if (lines.equals(FORMAT)) {
			TITLE.forEach(title::add);
			return title;
		}

		for (String line : lines) {
			if (line.contains("{commands}")) break;
			title.add(line);
		}

		return title;
	}

	private static void migratePagination(@NotNull ObjectNode pagination) {
		move(pagination, "format", "line");
		SWITCHES.forEach(rename -> move(pagination, rename.getKey(), rename.getValue()));
		for (Map.Entry<String, Map.Entry<String, String>> entry : ARROWS) {
			String arrow = entry.getKey();
			Map.Entry<String, String> old = entry.getValue();
			JsonNode template = pagination.remove(old.getKey());
			if (!(template instanceof TextNode text) || pagination.has(arrow)) continue;

			String value = text.asText();
			String migrated = ARROW_DEFAULTS.containsKey(value)
					? ARROW_DEFAULTS.get(value)
					: CLICK.matcher(value).replaceAll("").replace(old.getValue(), "{page}");
			pagination.put(arrow, migrated);
		}
	}

	private static void dropPagination(@NotNull ArrayNode body) {
		for (int index = body.size() - 1; index >= 0; index--) {
			String line = body.get(index).asText();
			if (line.trim().equals("{pagination}")) body.remove(index);
			else if (line.contains("{pagination}")) body.set(index, TextNode.valueOf(line.replace("{pagination}", "")));
		}
	}

	private static void move(@NotNull ObjectNode section, @NotNull String from, @NotNull String to) {
		JsonNode value = section.remove(from);
		if (value != null && !section.has(to)) section.set(to, value);
	}
}
