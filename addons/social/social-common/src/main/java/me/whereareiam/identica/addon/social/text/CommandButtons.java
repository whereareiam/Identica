package me.whereareiam.identica.addon.social.text;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

/**
 * Makes parts of a text run a command when they are clicked, under the alias the server's owner gave it.
 */
@RequiredArgsConstructor
public final class CommandButtons {
	private final @NotNull CommandService commands;

	/**
	 * Lets a click run a command.
	 *
	 * @param shown what is clicked
	 * @param command key of the command's definition
	 * @param arguments what follows the command
	 * @return the button; without a click when the command is disabled
	 */
	public @NotNull Value run(@NotNull Message shown, @NotNull String command, @NotNull String... arguments) {
		Value label = Value.nested(shown);

		return commands.commandLine(command)
				.<Value>map(alias -> Value.linked(label, Value.Link.runCommand(typed(alias, arguments))))
				.orElse(label);
	}

	/**
	 * Returns what a player types for a command, with the slash.
	 *
	 * @param command key of the command's definition
	 * @return the command as it is typed, or its key when it is disabled
	 */
	public @NotNull String line(@NotNull String command) {
		return typed(commands.commandLine(command).orElse(command));
	}

	private static String typed(String alias, String... arguments) {
		return ("/" + alias + " " + String.join(" ", arguments)).strip();
	}
}
