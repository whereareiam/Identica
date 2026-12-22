package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.annotation.AvailableWhilePending;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.feature.verification.model.VerificationDisablePendingState;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationCodeAttempt;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.state.PipelineInput;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Singleton
public class VerificationConfirmCommand extends ProtectedActionCommand<Void> {
	private static final String AUTHENTICATION = "authentication";

	private final VerificationMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationService verificationService;
	private final VerificationChallengeStore challengeStore;
	private final ConnectionCoordinator connectionCoordinator;
	private final DecisionDelivery delivery;
	private final VerificationResultRenderer resultRenderer;
	private final SessionService sessionService;

	@Inject
	public VerificationConfirmCommand(
			VerificationMessages messages,
			SessionMessages sessionMessages,
			VerificationService verificationService,
			VerificationChallengeStore challengeStore,
			ConnectionCoordinator connectionCoordinator,
			DecisionDelivery delivery,
			VerificationResultRenderer resultRenderer,
			SessionService sessionService
	) {
		super(verificationService);
		this.messages = messages;
		this.sessionMessages = sessionMessages;
		this.verificationService = verificationService;
		this.challengeStore = challengeStore;
		this.connectionCoordinator = connectionCoordinator;
		this.delivery = delivery;
		this.resultRenderer = resultRenderer;
		this.sessionService = sessionService;
	}

	@Override
	protected @NotNull SessionService sessionService() {
		return sessionService;
	}

	@Override
	protected @NotNull Message sessionRequired() {
		return sessionMessages.required();
	}

	@AvailableWhilePending
	@Definition("verification-confirm")
	@Command("2fa confirm <input>")
	public void confirm(@NotNull Actor sender, @Argument("input") String input) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;

		if (submitProtectedAction(identity, input))
			return;

		submitChallenge(identity, input);
	}

	private boolean submitProtectedAction(@NotNull Identity identity, @NotNull String input) {
		UUID accountUniqueId = identity.getAccountUniqueId();
		if (accountUniqueId == null) return false;

		VerificationDisablePendingState pendingDisable = challengeStore.findPendingDisable(accountUniqueId).orElse(null);
		if (pendingDisable == null) return false;

		StepUpResult result = confirmStepUp(accountUniqueId, input, "disable-method");
		switch (result.getStatus()) {
			case INVALID_CODE -> identity.send(messages.invalidCode());
			case CURRENT_SESSION_REQUIRED -> identity.send(messages.sessionRequired());
			case SELECTION_REQUIRED -> identity.send(messages.selection().required());
			case VERIFIED -> disable(identity, accountUniqueId, pendingDisable.getMethodId());
		}

		return true;
	}

	private void disable(@NotNull Identity identity, @NotNull UUID accountUniqueId, @NotNull String methodId) {
		challengeStore.clearPendingDisable(accountUniqueId);
		if (methodId.isBlank()) {
			identity.send(messages.noPending());
			return;
		}

		resultRenderer.presentDisableResult(identity, verificationService.disableMethod(accountUniqueId, methodId));
	}

	/**
	 * Hands the code to the pending journey. The pipeline asks {@link ChallengeCode} in the connection's turn, after
	 * every earlier run has finished, so a code typed before its prompt waits for the run that shows the prompt; the
	 * provider's verification step submits the code and answers with the prompt, the invalid-code message or the
	 * no-pending message.
	 */
	private void submitChallenge(@NotNull Identity identity, @NotNull String code) {
		ConnectionDecision decision = connectionCoordinator.advance(AdvanceRequest.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.identity(identity)
				.input(new ChallengeCode(code))
				.build()).toCompletableFuture().join();
		if (decision == null || decision.getStatus() == null) return;

		delivery.deliver(identity, decision);
		if (decision.getStatus() == ConnectionDecision.Status.NO_PENDING) identity.send(messages.noPending());
	}

	/**
	 * The typed code as input for the pending journey. Only a journey whose authentication challenge waits for a code
	 * takes it; any other journey, such as one still waiting for the password, declines it and leaves the player with
	 * the no-pending message.
	 */
	@RequiredArgsConstructor
	private final class ChallengeCode implements PipelineInput {
		private final @NotNull String code;

		@Override
		public boolean accepts(@NotNull PipelineState state) {
			ScenarioContext scenario = state.getScenario();
			if (scenario == null || !state.has(JourneyStateItem.KEY)) return false;

			UUID accountUniqueId = scenario.getAccountUniqueId();
			if (accountUniqueId == null) return false;

			return verificationService.hasActiveChallenge(accountUniqueId, providerId(scenario), AUTHENTICATION);
		}

		@Override
		public void applyTo(@NotNull PipelineState state) {
			state.put(VerificationCodeAttempt.KEY, new VerificationCodeAttempt(code));
		}

		private static @Nullable String providerId(@NotNull ScenarioContext scenario) {
			return scenario.getProvider() != null ? scenario.getProvider().getProviderId() : null;
		}
	}
}
