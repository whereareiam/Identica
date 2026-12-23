package me.whereareiam.identica.feature.verification.challenge;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationAttempt;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.state.PipelineInput;
import me.whereareiam.identica.pipeline.state.PipelineState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * Continues a login that waits for its verification with what the player answered, and tells the player the outcome.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class LoginVerification {
	private static final String AUTHENTICATION = "authentication";

	private final ConnectionCoordinator connectionCoordinator;
	private final VerificationChallengeLifecycle challengeLifecycle;
	private final DecisionDelivery delivery;

	/**
	 * Tells whether a challenge of this purpose guards a login, rather than an action of a player who is logged in.
	 */
	static boolean isLogin(@Nullable String purpose) {
		return AUTHENTICATION.equalsIgnoreCase(purpose);
	}

	/**
	 * Hands an answer to the pipeline, which asks in the connection's turn whether the login waits for one.
	 *
	 * @param identity the waiting player
	 * @param interaction the answer
	 * @return completes with whether the login waited for an answer
	 */
	public @NotNull CompletionStage<Boolean> answer(@NotNull Identity identity, @NotNull VerificationInteraction interaction) {
		return connectionCoordinator.advance(AdvanceRequest.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.identity(identity)
				.input(new Answer(interaction))
				.build()).thenApply(decision -> present(identity, decision));
	}

	private boolean present(@NotNull Identity identity, @Nullable ConnectionDecision decision) {
		if (decision == null || decision.getStatus() == null) return false;

		delivery.deliver(identity, decision);

		return decision.getStatus() != ConnectionDecision.Status.NO_PENDING;
	}

	/**
	 * An answer only a login with an active challenge takes, so one given while the login waits for something else,
	 * such as the password, is turned away.
	 */
	@RequiredArgsConstructor
	private final class Answer implements PipelineInput {
		private final @NotNull VerificationInteraction interaction;

		@Override
		public boolean accepts(@NotNull PipelineState state) {
			ScenarioContext scenario = state.getScenario();
			if (scenario == null || !state.has(JourneyStateItem.KEY)) return false;

			UUID accountUniqueId = scenario.getAccountUniqueId();
			if (accountUniqueId == null) return false;

			String providerId = scenario.getProvider() != null ? scenario.getProvider().getProviderId() : null;
			return challengeLifecycle.hasActiveChallenge(accountUniqueId, providerId, AUTHENTICATION);
		}

		@Override
		public void applyTo(@NotNull PipelineState state) {
			state.put(VerificationAttempt.KEY, new VerificationAttempt(interaction));
		}
	}
}
