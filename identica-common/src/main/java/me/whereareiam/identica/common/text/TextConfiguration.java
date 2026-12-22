package me.whereareiam.identica.common.text;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.multibindings.OptionalBinder;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.platform.adapter.LoadingScreen;
import me.whereareiam.identica.lifecycle.RuntimeLifecycle;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.text.AccountMessages;
import me.whereareiam.identica.text.ConnectionMessages;
import me.whereareiam.identica.text.GeneratedAccountMessages;
import me.whereareiam.identica.text.GeneratedConnectionMessages;
import me.whereareiam.identica.text.GeneratedMigrationMessages;
import me.whereareiam.identica.text.GeneratedProviderChoiceMessages;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.GeneratedUsernameMessages;
import me.whereareiam.identica.text.MigrationMessages;
import me.whereareiam.identica.text.ProviderChoiceMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.text.UsernameMessages;

/**
 * Binds the texts of core, the service that shows them and the prompts.
 */
public class TextConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(ConnectionMessages.class).to(GeneratedConnectionMessages.class);
		bind(SessionMessages.class).to(GeneratedSessionMessages.class);
		bind(AccountMessages.class).to(GeneratedAccountMessages.class);
		bind(MigrationMessages.class).to(GeneratedMigrationMessages.class);
		bind(UsernameMessages.class).to(GeneratedUsernameMessages.class);
		bind(ProviderChoiceMessages.class).to(GeneratedProviderChoiceMessages.class);
		bind(ScenarioMessages.class).to(GeneratedScenarioMessages.class);

		bind(TextService.class).to(DefaultTextService.class);
		Multibinder.newSetBinder(binder(), RuntimeLifecycle.class).addBinding().to(DefaultTextService.class);
		bind(PromptService.class).to(DefaultPromptService.class).asEagerSingleton();
		bind(DecisionDelivery.class).to(DefaultDecisionDelivery.class);
		bind(ClientLifecycle.class).asEagerSingleton();
		OptionalBinder.newOptionalBinder(binder(), LoadingScreen.class)
				.setDefault()
				.toInstance(connectionUniqueId -> false);
	}
}
