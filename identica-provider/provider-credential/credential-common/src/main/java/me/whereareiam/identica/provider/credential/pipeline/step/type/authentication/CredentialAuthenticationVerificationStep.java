package me.whereareiam.identica.provider.credential.pipeline.step.type.authentication;

import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Singleton;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationCodeAttempt;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.journey.step.StatefulStep;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.provider.credential.CredentialConstants;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.pipeline.step.base.AbstractCredentialStep;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Singleton
public class CredentialAuthenticationVerificationStep extends AbstractCredentialStep implements StatefulStep {
	private final CredentialMessages messages;
	private final ProviderLinkPersistenceService providerLinkPersistenceService;

	private final @NotNull FeatureRegistry features;
	private final @NotNull Injector injector;

	@Inject
	public CredentialAuthenticationVerificationStep(
			CredentialMessages messages,
			ProviderLinkPersistenceService providerLinkPersistenceService,
			@NotNull FeatureRegistry features,
			@NotNull Injector injector
	) {
		super("password-authentication-verification");
		this.features = features;
		this.injector = injector;
		this.messages = messages;
		this.providerLinkPersistenceService = providerLinkPersistenceService;
	}

	@Override
	public int order() {
		return 20;
	}

	@Override
	public @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		String code = takeCode(state);
		if (!features.isEnabled("credential", "verification"))
			return CompletableFuture.completedFuture(StepResult.complete(context));

		String providerSubject = requireProviderSubject(context);
		UUID uniqueId = providerLinkPersistenceService.findBySubject(CredentialConstants.PROVIDER_ID, providerSubject)
				.map(AccountProviderLink::getUniqueId)
				.orElse(null);
		if (uniqueId == null) {
			Logger.debug(
					"Credential verification skipped missing provider link connection=%s username=%s subject=%s",
					context.getConnectionUniqueId(),
					context.getUsername(),
					providerSubject
			);
			return CompletableFuture.completedFuture(StepResult.complete(context));
		}

		VerificationResolutionResult result = injector.getInstance(VerificationService.class).resolveVerification(VerificationResolutionRequest.builder()
				.uniqueId(uniqueId)
				.providerId(CredentialConstants.PROVIDER_ID)
				.purpose("authentication")
				.code(code)
				.build());
		Logger.debug(
				"Credential verification resolved connection=%s username=%s uniqueId=%s status=%s method=%s challenge=%s required=%s",
				context.getConnectionUniqueId(),
				context.getUsername(),
				uniqueId,
				result.getStatus(),
				result.getMethodId(),
				result.getChallengeId(),
				result.isRequired()
		);

		return CompletableFuture.completedFuture(toStepResult(result, context));
	}

	private StepResult toStepResult(
			@NotNull VerificationResolutionResult result,
			@NotNull ScenarioContext context
	) {
		VerificationResolutionStatus status = result.getStatus();
		if (status == VerificationResolutionStatus.SATISFIED || status == VerificationResolutionStatus.SKIPPED)
			return StepResult.complete(context);

		if (status == VerificationResolutionStatus.WAITING)
			return StepResult.waiting(VerificationPrompts.CODE, messages.verification().code());
		if (status == VerificationResolutionStatus.REJECTED)
			return StepResult.waiting(VerificationPrompts.CODE, rejectionMessage(result));

		if (status == VerificationResolutionStatus.DENIED)
			return StepResult.denied(result.getMethodId() == null
					? messages.verification().required()
					: messages.verification().unavailable());

		return StepResult.failed();
	}

	/**
	 * Takes the code a player typed out of the run's state, so it reaches only this run's resolution.
	 */
	private static @Nullable String takeCode(@NotNull PipelineState state) {
		VerificationCodeAttempt attempt = state.get(VerificationCodeAttempt.KEY).orElse(null);
		if (attempt == null) return null;

		state.remove(VerificationCodeAttempt.KEY);
		return attempt.getCode();
	}

	/**
	 * Asks again for a code the challenge did not take: a wrong code is invalid, and a code without a challenge to
	 * take it finds nothing pending.
	 */
	private @NotNull Message rejectionMessage(@NotNull VerificationResolutionResult result) {
		VerificationMessages verification = injector.getInstance(VerificationMessages.class);
		if (result.getRejection() == VerificationChallengeStatus.INVALID)
			return verification.invalidCode();

		return verification.noPending();
	}
}
