package me.whereareiam.identica.adapter.command.testing;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.command.CommandService;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Links to commands in tests, where every command is enabled and typed as the key of its definition.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TestCommandLinks {
	/**
	 * Creates the links.
	 *
	 * @return links to {@code /<definition> <arguments>}
	 */
	public static @NotNull CommandLinks create() {
		CommandService commands = mock(CommandService.class);
		when(commands.commandLine(anyString())).thenAnswer(call -> Optional.of(call.getArgument(0, String.class)));

		return new CommandLinks(() -> commands);
	}
}
