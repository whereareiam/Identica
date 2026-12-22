package me.whereareiam.identica.provider.credential.pipeline.step.type.migration;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.pipeline.step.base.AbstractCredentialPasswordStep;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

@Singleton
public class CredentialMigrationAuthenticationStep extends AbstractCredentialPasswordStep {
	@Inject
	public CredentialMigrationAuthenticationStep(
			CredentialMessages messages,
			Provider<Engine> coreSettingsProvider,
			CredentialAccountService credentialService,
			CryptographyService cryptographyService,
			EventManager eventManager
	) {
		super(
				"password-migration-authentication",
				messages,
				coreSettingsProvider,
				credentialService,
				cryptographyService,
				eventManager
		);
	}

	@Override
	public int order() {
		return 10;
	}

	@Override
	protected @NotNull StepResult handleMissingCredential(@NotNull ScenarioContext context) {
		return StepResult.proceed(context);
	}

	@Override
	protected @NotNull Message promptMessage() {
		return messages.migration().passwordPrompt();
	}

	@Override
	protected @NotNull Message invalidMessage() {
		return messages.migration().passwordInvalid();
	}

	@Override
	protected @NotNull StepResult successResult(@NotNull ScenarioContext context) {
		return StepResult.complete(context);
	}
}
