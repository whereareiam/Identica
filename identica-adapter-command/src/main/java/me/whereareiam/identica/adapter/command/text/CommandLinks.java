package me.whereareiam.identica.adapter.command.text;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Makes parts of a text run or start one of Identica's commands when they are clicked, under the alias the
 * configuration gives it. A part whose command is disabled is shown without a click.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class CommandLinks {
	private final Provider<CommandService> commands;

	/**
	 * Lets a click run a command.
	 *
	 * @param shown        what is clicked
	 * @param definitionId key of the command's definition
	 * @param arguments    what follows the command
	 * @return the clickable value
	 */
	public @NotNull Value run(@NotNull Value shown, @NotNull String definitionId, @NotNull String... arguments) {
		return line(definitionId, arguments)
				.<Value>map(line -> Value.linked(shown, Value.Link.runCommand(line)))
				.orElse(shown);
	}

	/**
	 * Lets a click write the start of a command into the chat box, for the player to finish.
	 *
	 * @param shown        what is clicked
	 * @param definitionId key of the command's definition
	 * @param arguments    what follows the command
	 * @return the clickable value
	 */
	public @NotNull Value suggest(@NotNull Value shown, @NotNull String definitionId, @NotNull String... arguments) {
		return line(definitionId, arguments)
				.<Value>map(line -> Value.linked(shown, Value.Link.suggestCommand(line + " ")))
				.orElse(shown);
	}

	/**
	 * Puts values below each other.
	 *
	 * @param lines the values
	 * @return one value with a line for each
	 */
	public static @NotNull Value lines(@NotNull List<? extends Value> lines) {
		List<Value> joined = new ArrayList<>();
		for (Value line : lines) {
			if (!joined.isEmpty()) joined.add(Value.text("\n"));
			joined.add(line);
		}

		return Value.joined(joined);
	}

	/**
	 * Returns what a player types for a command, with the slash.
	 *
	 * @param definitionId key of the command's definition
	 * @param arguments    what follows the command
	 * @return the line, or empty when the command is disabled
	 */
	public @NotNull Optional<String> line(@NotNull String definitionId, @NotNull String... arguments) {
		return commands.get().commandLine(definitionId)
				.map(command -> "/" + String.join(" ", command, String.join(" ", arguments)).strip());
	}
}
