package me.whereareiam.identica.adapter.command.executor.admin;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.executor.HelpCommand;
import me.whereareiam.identica.identity.actor.Actor;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class AdminRootCommand {
	private final HelpCommand helpCommand;

	@Definition("admin")
	@Command("identica admin")
	public void command(@NotNull Actor sender) {
		helpCommand.command(sender, 1);
	}
}
