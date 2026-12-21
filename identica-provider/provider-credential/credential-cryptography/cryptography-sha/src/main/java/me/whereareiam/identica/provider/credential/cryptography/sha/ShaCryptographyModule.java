package me.whereareiam.identica.provider.credential.cryptography.sha;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.identica.provider.credential.PasswordCheck;

/**
 * Registers the SHA-2 checks for hashes brought from other plugins: {@code sha256} and
 * {@code sha512} hash once, {@code double-sha256} and {@code double-sha512} twice, and
 * {@code double-sha512-trimmed} twice with the hex LibreLogin writes, which drops leading zeros.
 */
public class ShaCryptographyModule extends AbstractModule {
	@Override
	protected void configure() {
		Multibinder<PasswordCheck> checks = Multibinder.newSetBinder(binder(), PasswordCheck.class);
		checks.addBinding().toInstance(new ShaPasswordCheck("sha256", "SHA-256", false, ShaPasswordCheck.Hex.FULL));
		checks.addBinding().toInstance(new ShaPasswordCheck("sha512", "SHA-512", false, ShaPasswordCheck.Hex.FULL));
		checks.addBinding().toInstance(new ShaPasswordCheck("double-sha256", "SHA-256", true, ShaPasswordCheck.Hex.FULL));
		checks.addBinding().toInstance(new ShaPasswordCheck("double-sha512", "SHA-512", true, ShaPasswordCheck.Hex.FULL));
		checks.addBinding().toInstance(new ShaPasswordCheck("double-sha512-trimmed", "SHA-512", true, ShaPasswordCheck.Hex.TRIMMED));
	}
}
