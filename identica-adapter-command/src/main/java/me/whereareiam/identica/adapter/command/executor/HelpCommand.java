package me.whereareiam.identica.adapter.command.executor;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.commandant.key.CommandantKeys;
import me.whereareiam.commandant.Help;
import me.whereareiam.commandant.Pagination;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.commandant.builder.HelpBuilder;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.CommandDefinition;
import me.whereareiam.identica.model.config.Commands;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotation.specifier.Range;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.Default;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Singleton
public class HelpCommand implements Reloadable {
	private final Provider<Commands> commandsProvider;
	private final Provider<CommandManager<Actor>> commandManagerProvider;
	private final Provider<CommandService> commandServiceProvider;

	private HelpBuilder<Actor> helpBuilder;

	@Inject
	public HelpCommand(
			@NotNull Provider<Commands> commandsProvider,
			@NotNull Provider<CommandManager<Actor>> commandManagerProvider,
			@NotNull Provider<CommandService> commandServiceProvider,
			@NotNull Registry<Reloadable> reloadableRegistry
	) {
		this.commandsProvider = commandsProvider;
		this.commandManagerProvider = commandManagerProvider;
		this.commandServiceProvider = commandServiceProvider;
		reloadableRegistry.register(this);
	}

	@Definition("help")
	@Command("identica help [page]")
	public void command(@NotNull Actor sender, @Argument("page") @Default("1") @Range(min = "1") int page) {
		getHelpBuilder().build(getFilteredCommands(sender), page).forEach(sender::send);
	}

	@NotNull
	private HelpBuilder<Actor> getHelpBuilder() {
		if (helpBuilder == null) {
			Commands.Behavior behavior = commandsProvider.get().getBehavior();
			Commands.Behavior.Pagination pagination = behavior.getPagination();
			String pageCommand = commandServiceProvider.get().commandLine("help").orElse("identica help");

			helpBuilder = Help.<Actor>builder()
					.host("Identica")
					.argumentNames(collectArgumentDescriptions())
					.pagination(Pagination.builder()
							.pageCommand(page -> "/" + pageCommand + " " + page)
							.showIfOnePage(pagination.isShowIfOnePage())
							.showPreviousOnFirst(pagination.isShowPreviousOnFirst())
							.showNextOnLast(pagination.isShowNextOnLast())
							.build())
					.itemsPerPage(behavior.getHelp().getCommandsPerPage())
					.sortAlphabetically(behavior.getHelp().isSortAlphabetically())
					.dedupeByDefinitionId(true)
					.build();
		}
		return helpBuilder;
	}

	@NotNull
	private Map<String, String> collectArgumentDescriptions() {
		return commandServiceProvider.get().getRegisteredDefinitions().values().stream()
				.map(CommandDefinition::getArguments)
				.filter(map -> map != null && !map.isEmpty())
				.flatMap(map -> map.entrySet().stream())
				.collect(Collectors.toMap(
						Map.Entry::getKey,
						Map.Entry::getValue,
						(existing, replacement) -> replacement
				));
	}

	@NotNull
	private Collection<org.incendo.cloud.Command<Actor>> getFilteredCommands(@NotNull Actor sender) {
		CommandManager<Actor> commandManager = commandManagerProvider.get();
		Map<String, CommandDefinition> definitions = commandServiceProvider.get().getRegisteredDefinitions();

		return commandManager.commands()
				.stream()
				.filter(command -> {
					String definitionId = command.commandMeta()
							.optional(CommandantKeys.DEFINITION_ID)
							.orElse(null);
					if (definitionId == null) return true;
					CommandDefinition definition = definitions.get(definitionId);
					return definition == null || !definition.isHide();
				})
				.filter(command -> commandManager.hasPermission(sender, command.commandPermission().permissionString()))
				.collect(Collectors.toList());
	}

	@Override
	public void reload() {
		helpBuilder = null;
	}
}
