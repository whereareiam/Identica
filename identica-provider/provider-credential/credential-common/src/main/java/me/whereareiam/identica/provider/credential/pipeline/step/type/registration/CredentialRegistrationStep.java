package me.whereareiam.identica.provider.credential.pipeline.step.type.registration;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.config.CredentialSettings;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.pipeline.step.base.AbstractCredentialSetupStep;
import me.whereareiam.identica.provider.credential.util.PasswordRules;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Singleton
public class CredentialRegistrationStep extends AbstractCredentialSetupStep {
	/**
	 * The step's name.
	 */
	public static final String NAME = "password-registration";

	@Inject
	public CredentialRegistrationStep(
			CredentialMessages messages,
			Provider<CredentialSettings> settingsProvider,
			Provider<Engine> coreSettingsProvider,
			CredentialAccountService credentialService,
			CryptographyService cryptographyService,
			PasswordRules passwordPolicy
	) {
		super(
				NAME,
				messages,
				settingsProvider,
				coreSettingsProvider,
				credentialService,
				cryptographyService,
				passwordPolicy
		);
	}

	@Override
	public int order() {
		return 10;
	}

	@Override
	protected long ttlMs() {
		return registrationTtlMs();
	}

	@Override
	protected @Nullable StepResult existingCredentialResult(
			@NotNull ScenarioContext context,
			@Nullable CredentialAccount credential
	) {
		return null;
	}

	@Override
	protected @NotNull Message disabledMessage() {
		return messages.registration().disabled();
	}

	@Override
	protected @NotNull Message registerPrompt() {
		return messages.registration().prompt();
	}

	@Override
	protected @NotNull Message noPendingMessage() {
		return messages.registration().noPending();
	}
}
