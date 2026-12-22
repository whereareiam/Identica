package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.model.VerificationDisablePendingState;
import me.whereareiam.identica.feature.verification.model.VerificationDisableResult;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationCodeAttempt;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.auth.AuthContext;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.pipeline.state.PipelineInput;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@code /2fa confirm} hands the typed code to the pending journey. The pipeline asks in the connection's turn whether
 * the journey waits for a code, so a code typed while another run of the connection still holds the journey's state
 * is not turned away.
 */
@DisplayName("Verification Confirm Command")
class VerificationConfirmCommandTest {
	private final UUID accountUniqueId = UUID.randomUUID();
	private final Identity identity = mock(Identity.class);
	private final VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
	private final SessionService sessions = mock(SessionService.class);
	private final VerificationResultRenderer renderer = mock(VerificationResultRenderer.class);
	private final VerificationService verification = mock(VerificationService.class);
	private final ConnectionCoordinator coordinator = mock(ConnectionCoordinator.class);
	private final DecisionDelivery delivery = mock(DecisionDelivery.class);
	private final VerificationMessages messages = new GeneratedVerificationMessages();

	@BeforeEach
	void connectedPlayer() {
		when(identity.getAccountUniqueId()).thenReturn(accountUniqueId);
		when(identity.getConnectionUniqueId()).thenReturn(UUID.randomUUID());
		when(challenges.findPendingDisable(any())).thenReturn(Optional.empty());
	}

	static Stream<ConnectionDecision> denials() {
		return Stream.of(
				ConnectionDecision.deny(List.of()),
				ConnectionDecision.deny(Message.of("test.failed")),
				ConnectionDecision.requireReconnect(List.of()),
				ConnectionDecision.requireReconnect(List.of(Message.of("test.join-again")))
		);
	}

	@DisplayName("Hands a denial after the code over to the player, with or without a reason")
	@ParameterizedTest(name = "{0}")
	@MethodSource("denials")
	void deliversADenialAfterTheCode(ConnectionDecision decision) {
		answers(decision);

		confirm("123456");

		verify(delivery).deliver(identity, decision);
		verify(identity, never()).send(any());
	}

	@DisplayName("Hands a code typed before its prompt to the pipeline instead of looking for the journey itself")
	@Test
	void handsTheCodeToThePipeline() {
		ConnectionDecision decision = ConnectionDecision.waiting(VerificationPrompts.CODE, List.of(messages.invalidCode()));
		answers(decision);

		confirm("123456");

		PipelineState state = PipelineState.initial();
		input().applyTo(state);
		assertEquals("123456", state.get(VerificationCodeAttempt.KEY).orElseThrow().getCode());
		verify(delivery).deliver(identity, decision);
		verify(identity, never()).send(messages.noPending());
	}

	@DisplayName("The code is taken only by a journey whose authentication challenge waits for it")
	@Test
	void codeFitsOnlyAJourneyWithAnActiveChallenge() {
		answers(ConnectionDecision.noPending());
		confirm("123456");
		PipelineInput input = input();

		when(verification.hasActiveChallenge(accountUniqueId, "credential", "authentication")).thenReturn(true);
		assertTrue(input.accepts(pendingState(true)));
		assertFalse(input.accepts(pendingState(false)), "a journey that is not waiting must decline the code");

		when(verification.hasActiveChallenge(accountUniqueId, "credential", "authentication")).thenReturn(false);
		assertFalse(input.accepts(pendingState(true)), "a journey waiting for its password must decline the code");
	}

	@DisplayName("Shows the no-pending message when the pipeline declines the code")
	@Test
	void showsNoPendingWhenDeclined() {
		answers(ConnectionDecision.noPending());

		confirm("123456");

		verify(identity).send(messages.noPending());
	}

	@DisplayName("Confirms the method the account asked to disable, kept apart from the pipeline state")
	@Test
	@SuppressWarnings({"unchecked", "rawtypes"})
	void confirmsThePendingDisableOfTheAccount() {
		when(challenges.findPendingDisable(accountUniqueId))
				.thenReturn(Optional.of(new VerificationDisablePendingState("totp", 1234L)));
		when(sessions.findByUniqueId(accountUniqueId))
				.thenReturn(CompletableFuture.completedFuture(Optional.of(Session.builder().uniqueId(accountUniqueId).providerId("credential").build())));
		VerificationChallengeResult verified = VerificationChallengeResult.builder()
				.status(VerificationChallengeStatus.VERIFIED)
				.build();
		when(verification.submitChallenge(eq(accountUniqueId), eq("credential"), eq("disable-method"), any())).thenReturn(verified);
		VerificationDisableResult disabled = mock(VerificationDisableResult.class);
		when(verification.disableMethod(accountUniqueId, "totp")).thenReturn(disabled);

		confirm("123456");

		verify(challenges).clearPendingDisable(accountUniqueId);
		verify(renderer).presentDisableResult(identity, disabled);
		verify(coordinator, never()).advance(any());
	}

	private void answers(ConnectionDecision decision) {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(decision));
	}

	private void confirm(String code) {
		new VerificationConfirmCommand(
				messages,
				new GeneratedSessionMessages(),
				verification,
				challenges,
				coordinator,
				delivery,
				renderer,
				sessions
		).confirm(identity, code);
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
