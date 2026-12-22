package me.whereareiam.identica.provider.credential.pipeline.step.type.migration;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.pipeline.step.base.AbstractCredentialConfirmStep;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

@Singleton
public class CredentialMigrationConfirmStep extends AbstractCredentialConfirmStep {
	@Inject
	public CredentialMigrationConfirmStep(
			CredentialMessages messages,
			Provider<Engine> coreSettingsProvider,
			CredentialAccountService credentialService,
			CryptographyService cryptographyService
	) {
		super(
				"password-migration-confirm",
				CredentialMigrationRegistrationStep.NAME,
				messages,
				coreSettingsProvider,
				credentialService,
				cryptographyService
		);
	}

	@Override
	public int order() {
		return 20;
	}

	@Override
	protected @NotNull Message registerPrompt() {
		return messages.migration().prompt();
	}

	@Override
	protected @NotNull Message confirmPrompt() {
		return messages.migration().repeatPrompt();
	}

	@Override
	protected @NotNull Message mismatchMessage() {
		return messages.migration().mismatch();
	}
}
