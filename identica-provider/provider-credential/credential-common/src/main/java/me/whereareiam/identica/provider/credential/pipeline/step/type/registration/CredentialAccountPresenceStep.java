package me.whereareiam.identica.provider.credential.pipeline.step.type.registration;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.CredentialPrompts;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.pipeline.step.base.AbstractCredentialAttemptStep;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

@Singleton
public class CredentialAccountPresenceStep extends AbstractCredentialAttemptStep {
	private final CredentialMessages messages;
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;

	@Inject
	public CredentialAccountPresenceStep(
			CredentialMessages messages,
			Provider<Engine> coreSettingsProvider,
			CredentialAccountService credentialService,
			CryptographyService cryptographyService,
			EventManager eventManager
	) {
		super("password-credential-presence", coreSettingsProvider, eventManager);
		this.messages = messages;
		this.credentialService = credentialService;
		this.cryptographyService = cryptographyService;
	}

	@Override
	public int order() {
		return 5;
	}

	@Override
	public @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		String providerSubject = requireProviderSubject(context);

		CredentialAccount existing = credentialService.find(providerSubject).orElse(null);
		if (existing == null)
			return CompletableFuture.completedFuture(StepResult.proceed(context));

		return CompletableFuture.completedFuture(handleExisting(context, state, existing));
	}

	private StepResult handleExisting(
			@NotNull ScenarioContext context,
			@NotNull PipelineState state,
			@NotNull CredentialAccount credential
	) {
		var input = consumeAuthenticationAttempt(state);
		if (input == null)
			return StepResult.waiting(CredentialPrompts.PASSWORD, messages.registration().alreadyRegistered(), messages.login().prompt());

		if (!cryptographyService.verify(credential, input.getPassword()))
			return rejectPassword(credential, context, messages.login().invalid());

		clearBruteForce(credential, context);
		return StepResult.complete(context);
	}
}
