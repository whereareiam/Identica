package me.whereareiam.identica.provider.credential.pipeline.step.base;

import com.google.inject.Provider;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.CredentialPrompts;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.pipeline.CredentialRegisterStateItem;
import me.whereareiam.identica.provider.credential.type.PasswordChangeReason;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public abstract class AbstractCredentialConfirmStep extends AbstractCredentialStatefulStep {
	protected final CredentialMessages messages;
	private final String setupStep;
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;

	protected AbstractCredentialConfirmStep(
			@NotNull String name,
			@NotNull String setupStep,
			@NotNull CredentialMessages messages,
			@NotNull Provider<Engine> coreSettingsProvider,
			@NotNull CredentialAccountService credentialService,
			@NotNull CryptographyService cryptographyService
	) {
		super(name, coreSettingsProvider);
		this.messages = messages;
		this.setupStep = setupStep;
		this.credentialService = credentialService;
		this.cryptographyService = cryptographyService;
	}

	@Override
	public final @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		String providerSubject = requireProviderSubject(context);

		CredentialRegisterStateItem pending = getRegisterState(state);
		if (pending == null) return CompletableFuture.completedFuture(StepResult.waitingAt(setupStep, CredentialPrompts.NEW_PASSWORD, registerPrompt()));

		var input = consumeRegistrationAttempt(state);
		if (input == null) return CompletableFuture.completedFuture(StepResult.waiting(CredentialPrompts.REPEAT_PASSWORD, confirmPrompt()));

		if (!input.isConfirm() || !matchesPending(input.getPassword(), pending)) {
			clearRegisterState(state);
			return CompletableFuture.completedFuture(StepResult.waitingAt(
					setupStep,
					CredentialPrompts.NEW_PASSWORD,
					mismatchMessage(),
					registerPrompt()
			));
		}

		boolean registered = credentialService.register(
				providerSubject,
				pending.getPasswordHash(),
				pending.getHashingMethod(),
				PasswordChangeReason.REGISTER
		).isPresent();
		clearRegisterState(state);
		if (!registered) return CompletableFuture.completedFuture(StepResult.failed());

		return CompletableFuture.completedFuture(StepResult.complete(context));
	}

	protected abstract @NotNull Message registerPrompt();

	protected abstract @NotNull Message confirmPrompt();

	protected abstract @NotNull Message mismatchMessage();

	private boolean matchesPending(
			@NotNull String candidate,
			@NotNull CredentialRegisterStateItem pending
	) {
		return cryptographyService.verify(
				candidate,
				pending.getPasswordHash(),
				pending.getHashingMethod()
		);
	}
}
