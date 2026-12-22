package me.whereareiam.identica.adapter.command;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.lifecycle.RuntimeLifecycle;
import me.whereareiam.identica.text.EarlierTexts;

public class CommandConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(CommandMessages.class).to(GeneratedCommandMessages.class);
		bind(CommandService.class).to(DefaultCommandService.class).asEagerSingleton();
		Multibinder.newSetBinder(binder(), RuntimeLifecycle.class).addBinding().to(DefaultCommandService.class);
		Multibinder.newSetBinder(binder(), EarlierTexts.class)
				.addBinding()
				.toInstance(EarlierTexts.beside(CommandConfiguration.class));
	}
}
