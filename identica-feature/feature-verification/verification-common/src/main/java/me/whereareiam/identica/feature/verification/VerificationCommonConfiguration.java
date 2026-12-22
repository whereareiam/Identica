package me.whereareiam.identica.feature.verification;

import com.google.inject.AbstractModule;
import com.google.inject.Singleton;
import com.google.inject.TypeLiteral;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.multibindings.ProvidesIntoSet;
import com.google.inject.name.Named;
import com.google.inject.name.Names;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.command.VerificationCommandRegistrar;
import me.whereareiam.identica.feature.verification.command.executor.VerificationCommand;
import me.whereareiam.identica.feature.verification.command.executor.VerificationConfirmCommand;
import me.whereareiam.identica.feature.verification.command.executor.VerificationEnrollmentCommand;
import me.whereareiam.identica.feature.verification.command.executor.VerificationSelectionCommand;
import me.whereareiam.identica.feature.verification.command.executor.admin.VerificationResetCommand;
import me.whereareiam.identica.feature.verification.config.VerificationCommands;
import me.whereareiam.identica.feature.verification.config.migration.VerificationConfigMigrations;
import me.whereareiam.identica.feature.verification.config.provider.VerificationCommandsProvider;
import me.whereareiam.identica.feature.verification.config.provider.VerificationSettingsProvider;
import me.whereareiam.identica.feature.verification.enrollment.VerificationEnrollmentStore;
import me.whereareiam.identica.feature.verification.recovery.DefaultVerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.type.totp.TotpClock;
import me.whereareiam.identica.feature.verification.type.totp.TotpVerificationMethod;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.strata.MigrationStream;
import me.whereareiam.strata.adapter.configura.ConfigContext;

import java.nio.file.Path;
import java.time.InstantSource;

public class VerificationCommonConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(VerificationCommands.class).toProvider(VerificationCommandsProvider.class);
		bind(VerificationMessages.class).to(GeneratedVerificationMessages.class);
		bind(VerificationSettings.class).toProvider(VerificationSettingsProvider.class);
		bind(VerificationEnrollmentStore.class).in(com.google.inject.Singleton.class);
		bind(VerificationChallengeStore.class).in(com.google.inject.Singleton.class);
		bind(VerificationService.class).to(DefaultVerificationService.class).in(com.google.inject.Singleton.class);
		bind(VerificationRecoveryCodes.class).to(DefaultVerificationRecoveryCodes.class).in(com.google.inject.Singleton.class);
		bind(VerificationRegistry.class).to(DefaultVerificationRegistry.class).in(com.google.inject.Singleton.class);
		bind(TotpClock.class).toInstance(new TotpClock(InstantSource.system()));
		Multibinder.newSetBinder(binder(), VerificationMethod.class)
				.addBinding()
				.to(TotpVerificationMethod.class);
		Multibinder.newSetBinder(binder(), EarlierTexts.class)
				.addBinding()
				.toInstance(EarlierTexts.beside(VerificationConfigMigrations.class));

		Multibinder<Object> commands = Multibinder.newSetBinder(
				binder(),
				new TypeLiteral<>() {},
				Names.named("verificationCommandInstances")
		);
		commands.addBinding().to(VerificationCommand.class);
		commands.addBinding().to(VerificationEnrollmentCommand.class);
		commands.addBinding().to(VerificationConfirmCommand.class);
		commands.addBinding().to(VerificationSelectionCommand.class);
		commands.addBinding().to(VerificationResetCommand.class);

		bind(VerificationCommandRegistrar.class).in(com.google.inject.Singleton.class);
	}

	/**
	 * Adds this feature's configuration migrations to those Identica runs before any document is read.
	 */
	@ProvidesIntoSet
	@Singleton
	MigrationStream<ConfigContext> verificationConfigMigrations(Configura configura, @Named("dataPath") Path dataPath) {
		return VerificationConfigMigrations.on(configura, dataPath);
	}
}
