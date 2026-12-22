package me.whereareiam.identica.adapter.command.executor;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.identity.actor.Actor;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor(onConstructor = @__(@Inject))
public class MainCommand {
	private final HelpCommand helpCommand;

	@Definition("main")
	@Command("identica")
	public void command(@NotNull Actor sender) {
		helpCommand.command(sender, 1);
	}
}

