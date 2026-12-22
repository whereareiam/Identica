package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.identica.command.CommandService;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Command Links")
class CommandLinksTest {
	private final CommandService commands = mock(CommandService.class);
	private final CommandLinks links = new CommandLinks(() -> commands);
	private final Value shown = Value.text("shown");

	@BeforeEach
	void renameTheCommand() {
		when(commands.commandLine("rename")).thenReturn(Optional.of("id umbenennen"));
		when(commands.commandLine("disabled")).thenReturn(Optional.empty());
	}

	@DisplayName("Runs a command under its configured alias with its arguments")
	@Test
	void runsACommand() {
		assertEquals(Value.linked(shown, Value.Link.runCommand("/id umbenennen Alice Bob")), links.run(shown, "rename", "Alice", "Bob"));
		assertEquals(Value.linked(shown, Value.Link.runCommand("/id umbenennen")), links.run(shown, "rename"));
	}

	@DisplayName("Suggests a command with a space after it for the player to continue")
	@Test
	void suggestsACommand() {
		assertEquals(Value.linked(shown, Value.Link.suggestCommand("/id umbenennen Alice ")), links.suggest(shown, "rename", "Alice"));
	}

	@DisplayName("Shows a part without a click while its command is disabled")
	@Test
	void showsAPartOfADisabledCommandWithoutAClick() {
		assertSame(shown, links.run(shown, "disabled", "Alice"));
		assertSame(shown, links.suggest(shown, "disabled", "Alice"));
		assertEquals(Optional.empty(), links.line("disabled"));
	}

	@DisplayName("Puts values below each other, with nothing before the first or after the last")
	@Test
	void joinsLines() {
		Value second = Value.text("second");

		assertEquals(Value.joined(List.of(shown, Value.text("\n"), second)), CommandLinks.lines(List.of(shown, second)));
		assertEquals(Value.joined(List.of(shown)), CommandLinks.lines(List.of(shown)));
		assertEquals(Value.joined(List.of()), CommandLinks.lines(List.of()));
	}
}
