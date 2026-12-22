package me.whereareiam.identica.provider.credential.pipeline.step.base;

import com.google.inject.Provider;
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
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public abstract class AbstractCredentialPasswordStep extends AbstractCredentialAttemptStep {
	protected final CredentialMessages messages;
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;

	protected AbstractCredentialPasswordStep(
			@NotNull String name,
			@NotNull CredentialMessages messages,
			@NotNull Provider<Engine> coreSettingsProvider,
			@NotNull CredentialAccountService credentialService,
			@NotNull CryptographyService cryptographyService,
			@NotNull EventManager eventManager
	) {
		super(name, coreSettingsProvider, eventManager);
		this.messages = messages;
		this.credentialService = credentialService;
		this.cryptographyService = cryptographyService;
	}

	@Override
	public final @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		String providerSubject = requireProviderSubject(context);

		CredentialAccount credential = credentialService.find(providerSubject).orElse(null);
		if (credential == null) return CompletableFuture.completedFuture(handleMissingCredential(context));

		var input = consumeAuthenticationAttempt(state);
		if (input == null) return CompletableFuture.completedFuture(StepResult.waiting(CredentialPrompts.PASSWORD, promptMessage()));

		if (!cryptographyService.verify(credential, input.getPassword()))
			return CompletableFuture.completedFuture(rejectPassword(credential, context, invalidMessage()));

		clearBruteForce(credential, context);
		return CompletableFuture.completedFuture(successResult(context));
	}

	protected abstract @NotNull StepResult handleMissingCredential(@NotNull ScenarioContext context);

	protected abstract @NotNull Message promptMessage();

	protected abstract @NotNull Message invalidMessage();

	protected abstract @NotNull StepResult successResult(@NotNull ScenarioContext context);
}
