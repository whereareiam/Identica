package me.whereareiam.identica.provider.credential.pipeline.step.type.authentication;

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
public class CredentialAuthenticationPasswordStep extends AbstractCredentialPasswordStep {
	@Inject
	public CredentialAuthenticationPasswordStep(
			CredentialMessages messages,
			Provider<Engine> coreSettingsProvider,
			CredentialAccountService credentialService,
			CryptographyService cryptographyService,
			EventManager eventManager
	) {
		super(
				"password-authentication-password",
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
		return StepResult.denied(messages.login().notRegistered());
	}

	@Override
	protected @NotNull Message promptMessage() {
		return messages.login().prompt();
	}

	@Override
	protected @NotNull Message invalidMessage() {
		return messages.login().invalid();
	}

	@Override
	protected @NotNull StepResult successResult(@NotNull ScenarioContext context) {
		return StepResult.proceed(context);
	}
}
