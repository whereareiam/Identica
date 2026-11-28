package me.whereareiam.identica.adapter.command.serializer;

import me.whereareiam.commandant.Help;
import me.whereareiam.commandant.Pagination;
import me.whereareiam.identica.Serializer;
import me.whereareiam.identica.model.config.Messages;
import me.whereareiam.keystone.model.SerializerOptions;
import me.whereareiam.keystone.serializer.SerializerEngine;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.description.CommandDescription;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.incendo.cloud.parser.standard.StringParser.stringParser;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HelpTranslatorTest {
	private final CommandManager<Object> manager = new CommandManager<>(ExecutionCoordinator.simpleCoordinator(), CommandRegistrationHandler.nullCommandRegistrationHandler()) {
		@Override
		public boolean hasPermission(@NotNull Object sender, @NotNull String permission) {
			return true;
		}
	};
	private final Messages messages = new Messages();
	private final HelpTranslator translator = new HelpTranslator(() -> messages);

	@BeforeEach
	void setUp() {
		SerializerEngine serializer = mock(SerializerEngine.class);
		when(serializer.getPlaceholderFormat()).thenReturn(SerializerOptions.PlaceholderFormat.CURLY_BRACES);
		Serializer.initialize(() -> serializer);

		Messages.Commands.Help help = new Messages.Commands.Help();
		help.setTitle(List.of("<green>{host}</green> help"));
		help.setCommand("/{command}{arguments} - {description}");
		help.setArgument("[{name}]");
		help.setOptionalArgument("({name})");
		help.setEmpty("No commands");
		Messages.Commands.Pagination pagination = new Messages.Commands.Pagination();
		pagination.setLine("{previous}Page {current}/{max}{next}");
		pagination.setPrevious("« ");
		pagination.setNext(" »");
		Messages.Commands commands = new Messages.Commands();
		commands.setHelp(help);
		commands.setPagination(pagination);
		messages.setCommands(commands);
	}

	@Test
	void rendersTheHelpWithIdenticasTexts() {
		List<Command<Object>> commands = List.of(manager.commandBuilder("identica")
				.literal("ban")
				.required("target", stringParser())
				.commandDescription(CommandDescription.commandDescription("Bans a player"))
				.build());

		Component help = translator.render(help().build(commands, 1));

		assertEquals("Identica help\n/identica ban [target] - Bans a player", plain(help));
	}

	@Test
	void rendersThePageLineWithArrowsThatOpenTheirPage() {
		List<Command<Object>> commands = new ArrayList<>();
		IntStream.range(0, 3).forEach(index -> commands.add(manager.commandBuilder("identica").literal("command" + index).build()));

		Component help = translator.render(help().build(commands, 2));

		assertTrue(plain(help).endsWith("\n« Page 2/3 »"), plain(help));
		List<ClickEvent> clicks = new ArrayList<>();
		collectClicks(help, clicks);
		assertEquals(List.of(ClickEvent.runCommand("/identica help 1"), ClickEvent.runCommand("/identica help 3")), clicks);
	}

	@Test
	void leavesOtherTranslatableComponentsAsTheyAre() {
		Component other = Component.translatable("identica.other");

		assertEquals(other, translator.render(other));
	}

	private Help.Builder<Object> builder() {
		return Help.builder(HelpTranslator.HELP, HelpTranslator.ARGUMENTS);
	}

	private me.whereareiam.commandant.builder.HelpBuilder<Object> help() {
		return builder()
				.host("Identica")
				.itemsPerPage(1)
				.pagination(Pagination.builder(HelpTranslator.PAGINATION, HelpTranslator.ARGUMENTS)
						.pageCommand(page -> "/identica help " + page)
						.build())
				.build();
	}

	private static void collectClicks(Component component, List<ClickEvent> clicks) {
		if (component.clickEvent() != null) clicks.add(component.clickEvent());
		component.children().forEach(child -> collectClicks(child, clicks));
	}

	private static String plain(Component component) {
		return PlainTextComponentSerializer.plainText().serialize(component);
	}
}
