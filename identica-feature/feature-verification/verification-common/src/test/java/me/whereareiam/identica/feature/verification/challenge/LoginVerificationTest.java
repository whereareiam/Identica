package me.whereareiam.identica.feature.verification.challenge;

import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationAttempt;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.AuthContext;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.pipeline.state.PipelineInput;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@code /2fa confirm} hands the typed code to the pending journey. The pipeline asks in the connection's turn whether
 * the journey waits for a code, so a code typed while another run of the connection still holds the journey's state
 * is not turned away.
 */
/**
 * What a login that waits for its verification does with an answer.
 */
@DisplayName("Login Verification")
class LoginVerificationTest {
	private final UUID accountUniqueId = UUID.randomUUID();
	private final Identity identity = mock(Identity.class);
	private final VerificationChallengeLifecycle challenges = mock(VerificationChallengeLifecycle.class);
	private final ConnectionCoordinator coordinator = mock(ConnectionCoordinator.class);
	private final DecisionDelivery delivery = mock(DecisionDelivery.class);
	private final VerificationInteraction interaction = CodeVerificationInteraction.builder()
			.subjectUniqueId(accountUniqueId)
			.code("123456")
			.build();

	@BeforeEach
	void connectedPlayer() {
		when(identity.getConnectionUniqueId()).thenReturn(UUID.randomUUID());
	}

	@DisplayName("Hands a denial after the answer over to the player")
	@Test
	void deliversADenial() {
		ConnectionDecision decision = ConnectionDecision.deny(Message.of("test.failed"));

		assertTrue(answer(decision));

		verify(delivery).deliver(identity, decision);
	}

	@DisplayName("Hands the answer to the pipeline and shows what the login still waits for")
	@Test
	void handsTheAnswerToThePipeline() {
		ConnectionDecision decision = ConnectionDecision.waiting(VerificationPrompts.CODE, List.of(Message.of("test.invalid")));

		assertTrue(answer(decision));

		PipelineState state = PipelineState.initial();
		input().applyTo(state);
		assertSame(interaction, state.get(VerificationAttempt.KEY).orElseThrow().getInteraction());
		verify(delivery).deliver(identity, decision);
	}

	@DisplayName("Is taken only by a journey whose authentication challenge waits for it")
	@Test
	void fitsOnlyAJourneyWithAnActiveChallenge() {
		answer(ConnectionDecision.noPending());
		PipelineInput input = input();

		when(challenges.hasActiveChallenge(accountUniqueId, "credential", "authentication")).thenReturn(true);
		assertTrue(input.accepts(pendingState(true)));
		assertFalse(input.accepts(pendingState(false)), "a journey that is not waiting must decline the answer");

		when(challenges.hasActiveChallenge(accountUniqueId, "credential", "authentication")).thenReturn(false);
		assertFalse(input.accepts(pendingState(true)), "a journey waiting for its password must decline the answer");
	}

	@DisplayName("Tells the caller when no login waited")
	@Test
	void reportsWhenNothingWaited() {
		assertFalse(answer(ConnectionDecision.noPending()));
	}

	private boolean answer(ConnectionDecision decision) {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(decision));

		return new LoginVerification(coordinator, challenges, delivery).answer(identity, interaction).toCompletableFuture().join();
	}

	private PipelineInput input() {
		ArgumentCaptor<AdvanceRequest> request = ArgumentCaptor.forClass(AdvanceRequest.class);
		verify(coordinator).advance(request.capture());
		return request.getValue().getInput();
	}

	private PipelineState pendingState(boolean waiting) {
		PipelineState state = PipelineState.initial();
		state.setPipelineType(PipelineType.AUTHENTICATION);
		state.setScenario(AuthContext.builder()
				.identity(new ConnectionIdentity(accountUniqueId, "PlayerOne", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "PlayerOne"))
				.build());
		if (waiting) state.put(JourneyStateItem.KEY, new JourneyStateItem(null, 0), 60_000L);
		return state;
	}
}
