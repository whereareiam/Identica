package me.whereareiam.identica.common.attempt;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.lifecycle.RuntimeLifecycle;

public class AttemptConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(Attempts.class).to(DefaultAttempts.class).asEagerSingleton();
		Multibinder.newSetBinder(binder(), RuntimeLifecycle.class).addBinding().to(AttemptLifecycle.class);
	}
}
