package me.whereareiam.identica.provider.credential.cryptography.bcrypt;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.identica.provider.credential.PasswordCheck;

public class BcryptCryptographyModule extends AbstractModule {
	@Override
	protected void configure() {
		Multibinder.newSetBinder(binder(), PasswordCheck.class)
				.addBinding()
				.to(BcryptCryptographyAlgorithm.class);
	}
}
