package me.whereareiam.identica.adapter.command.executor;

import me.whereareiam.commandant.key.CommandantKeys;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.adapter.command.testing.TestCommandManager;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.common.config.defaults.CommandsDefaults;
import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.CommandDefinition;
import me.whereareiam.identica.model.config.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.incendo.cloud.Command;
import org.incendo.cloud.description.CommandDescription;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.incendo.cloud.parser.standard.StringParser.stringParser;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Help Command")
class HelpCommandTest {
	private final TestCommandManager manager = new TestCommandManager(CommandRegistrationHandler.nullCommandRegistrationHandler());
	private final Commands commands = new CommandsDefaults().supply(new Commands());
	private final CommandService commandService = mock(CommandService.class);
	private TestPlayer player;
	private HelpCommand help;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void wordTheHelp(@TempDir Path folder) throws IOException {
		Path texts = folder.resolve("languages/en/commandant.yml");
		Files.createDirectories(texts.getParent());
		Files.writeString(texts, """
				help:
				  title: '<green>{host}</green> help'
				  command: '/{command}{arguments} - {description}'
				  argument: '[{name}]'
				  empty: No commands
				pagination:
				  line: '{previous}Page {current}/{max}{next}'
				  previous: '« '
				  next: ' »'
				""");
		player = new TestTexts(folder).join("Alice");

		when(commandService.commandLine("help")).thenReturn(Optional.of("id hilfe"));
		Registry<Reloadable> reloadables = mock(Registry.class);
		help = new HelpCommand(() -> commands, () -> manager, () -> commandService, reloadables);
		verify(reloadables).register(help);
	}

	@DisplayName("Shows the help with the configured texts and the configured names of arguments")
	@Test
	void showsTheHelpWithTheConfiguredTexts() {
		manager.command(manager.commandBuilder("identica")
				.literal("ban")
				.required("target", stringParser())
				.commandDescription(CommandDescription.commandDescription("Bans a player")));
		when(commandService.getRegisteredDefinitions()).thenReturn(Map.of(
				"ban", CommandDefinition.builder().arguments(Map.of("target", "Player")).build()
		));

		help.command(player, 1);

		assertEquals(List.of("Identica help", "/identica ban [Player] - Bans a player"), player.getAudience().chat());
	}

	@DisplayName("Shows pages of the configured size, whose arrows open their page under the configured alias")
	@Test
	void showsPagesOfTheConfiguredSize() {
		commands.getBehavior().getHelp().setCommandsPerPage(2);
		register("a", "b", "c", "d", "e");

		help.command(player, 2);

		assertEquals(List.of("c", "d"), listed());
		assertEquals("« Page 2/3 »", player.getAudience().chat().getLast());
		List<ClickEvent> clicks = new ArrayList<>();
		player.getAudience().components().forEach(component -> collectClicks(component, clicks));
		assertEquals(List.of(ClickEvent.runCommand("/id hilfe 1"), ClickEvent.runCommand("/id hilfe 3")), clicks);
	}

	@DisplayName("Uses the changed page size after a reload")
	@Test
	void usesTheChangedPageSizeAfterAReload() {
		register("a", "b", "c");
		commands.getBehavior().getHelp().setCommandsPerPage(1);
		help.command(player, 1);
		assertEquals(List.of("a"), listed());

		commands.getBehavior().getHelp().setCommandsPerPage(3);
		help.reload();
		help.command(player, 1);

		assertEquals(List.of("a", "a", "b", "c"), listed());
	}

	@DisplayName("Leaves out hidden commands")
	@Test
	void leavesOutHiddenCommands() {
		manager.command(command("shown").meta(CommandantKeys.DEFINITION_ID, "shown"));
		manager.command(command("hidden").meta(CommandantKeys.DEFINITION_ID, "hidden"));
		when(commandService.getRegisteredDefinitions()).thenReturn(Map.of(
				"shown", CommandDefinition.builder().build(),
				"hidden", CommandDefinition.builder().hide(true).build()
		));

		help.command(player, 1);

		assertEquals(List.of("shown"), listed());
	}

	@DisplayName("Leaves out commands the sender may not use, and says so when none is left")
	@Test
	void leavesOutCommandsWithoutPermission() {
		manager.command(command("ban").permission("identica.ban"));
		Actor sender = mock(Actor.class);
		when(sender.hasPermission("identica.ban")).thenReturn(false);
		doAnswer(call -> {
			player.send(call.getArgument(0));
			return null;
		}).when(sender).send(any());

		help.command(sender, 1);

		assertEquals(List.of("Identica help", "No commands"), player.getAudience().chat());
	}

	private void register(String... names) {
		for (String name : names) manager.command(command(name));
	}

	private Command.Builder<Actor> command(String name) {
		return manager.commandBuilder("identica").literal(name);
	}

	/** The commands the player was shown, by what follows the root. */
	private List<String> listed() {
		return player.getAudience().chat().stream()
				.filter(line -> line.startsWith("/identica "))
				.map(line -> line.substring("/identica ".length()).split(" ")[0])
				.toList();
	}

	private static void collectClicks(Component component, List<ClickEvent> clicks) {
		if (component.clickEvent() != null) clicks.add(component.clickEvent());
		component.children().forEach(child -> collectClicks(child, clicks));
	}
}
