package me.whereareiam.identica.feature.verification.challenge;

import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.challenge.VerificationStateCodec;
import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeContext;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.process.VerificationChallengeProcess;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.address.AccountAddressService;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VerificationChallengeLifecycleTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final UUID CONNECTION = UUID.randomUUID();
	private static final VerificationEnrollment ENROLLMENT = VerificationEnrollment.builder().uniqueId(ACCOUNT).methodId("example").enrollmentId("default").build();

	private final VerificationPersistenceService persistence = mock(VerificationPersistenceService.class);
	private final VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
	private final VerificationStateCodec states = mock(VerificationStateCodec.class);
	private final VerificationRegistry methods = mock(VerificationRegistry.class);
	private final VerificationSettings settings = new VerificationDefaults().supply(new VerificationSettings());
	private final VerificationChallengeLifecycle lifecycle = new VerificationChallengeLifecycle(
			persistence, challenges, states, methods, () -> settings, mock(EventManager.class),
			new WrongCodeLimit(new DefaultAttempts(new AttemptMemory()), mock(AccountAddressService.class), () -> settings));

	private final VerificationMethod method = mock(VerificationMethod.class);
	@SuppressWarnings("unchecked")
	private final VerificationChallengeProcess<ExampleState> process = mock(VerificationChallengeProcess.class);

	@BeforeEach
	void prepareMethod() {
		when(method.descriptor()).thenReturn(VerificationMethodDescriptor.builder().id("example").build());
		doReturn(process).when(method).challenge();
		when(process.stateType()).thenReturn(ExampleState.class);
		when(states.encode(any())).thenReturn("{}");
		when(states.decode("{}", ExampleState.class)).thenReturn(new ExampleState());
		when(methods.find("example")).thenReturn(Optional.of(method));
		when(persistence.findEnrollments(ACCOUNT)).thenReturn(List.of(ENROLLMENT));
	}

	@Test
	void keepsAStartedChallengeWithEverythingItsAnswerNeeds() {
		VerificationProcessDisplay display = VerificationProcessDisplay.of(Message.of("test.own"));
		when(process.start(any())).thenReturn(VerificationChallengeResult.waiting(
				new ExampleState(), display));
		long before = System.currentTimeMillis();

		VerificationChallengeResult<?> result = start();

		PendingVerificationChallenge kept = kept();
		assertEquals(VerificationChallengeStatus.WAITING, result.getStatus());
		assertEquals(result.getChallengeId(), kept.getChallengeId());
		assertEquals(ACCOUNT, kept.getUniqueId());
		assertEquals("example", kept.getMethodId());
		assertEquals("credential", kept.getProviderId());
		assertEquals("authentication", kept.getPurpose());
		assertEquals(CONNECTION, kept.getConnectionUniqueId());
		assertEquals("203.0.113.24", kept.getAddress());
		assertSame(display, kept.getDisplay());
		assertEquals(ExampleState.class.getName(), kept.getStateType());
		assertEquals("{}", kept.getStatePayload());
		assertTrue(kept.getExpiresAt() >= before + settings.challengeTtlMillis());
	}

	@Test
	void tellsTheMethodWhichConnectionItVerifiesAndUntilWhen() {
		when(process.start(any())).thenReturn(VerificationChallengeResult.waiting(new ExampleState(), null));

		VerificationChallengeResult<?> result = start();

		ArgumentCaptor<VerificationChallengeContext<ExampleState>> context = ArgumentCaptor.captor();
		verify(process).start(context.capture());
		assertEquals(result.getChallengeId(), context.getValue().getChallengeId());
		assertEquals(CONNECTION, context.getValue().getConnectionUniqueId());
		assertEquals("203.0.113.24", context.getValue().getAddress());
		assertEquals(kept().getExpiresAt(), context.getValue().getExpiresAt());
	}

	@Test
	void keepsNothingWhenTheMethodAsksNothing() {
		when(process.start(any())).thenReturn(VerificationChallengeResult.of(
				VerificationChallengeStatus.METHOD_UNAVAILABLE, null, null, null, true));

		assertEquals(VerificationChallengeStatus.METHOD_UNAVAILABLE, start().getStatus());
		verify(challenges, never()).put(any());
	}

	@Test
	void forgetsARefusedChallenge() {
		when(process.start(any())).thenReturn(VerificationChallengeResult.waiting(new ExampleState(), null));
		start();
		PendingVerificationChallenge pending = kept();
		when(challenges.find(pending.getChallengeId())).thenReturn(Optional.of(pending));
		when(process.submit(any(), any(), any())).thenReturn(VerificationChallengeResult.of(
				VerificationChallengeStatus.DENIED, pending.getChallengeId(), "example", "credential", true));

		assertEquals(VerificationChallengeStatus.DENIED, lifecycle.submitChallengeInteraction(
				pending.getChallengeId(), CodeVerificationInteraction.builder().subjectUniqueId(ACCOUNT).code("no").build()).getStatus());

		verify(challenges).clear(eq(pending));
	}

	private VerificationChallengeResult<?> start() {
		return lifecycle.startChallenge(VerificationResolutionRequest.builder()
				.uniqueId(ACCOUNT)
				.providerId("credential")
				.purpose("authentication")
				.connectionUniqueId(CONNECTION)
				.address("203.0.113.24")
				.build(), List.of(ENROLLMENT), method, true);
	}

	private PendingVerificationChallenge kept() {
		ArgumentCaptor<PendingVerificationChallenge> kept = ArgumentCaptor.captor();
		verify(challenges).put(kept.capture());

		return kept.getValue();
	}

	@Getter
	@NoArgsConstructor
	private static final class ExampleState implements VerificationChallengeState {
		private int attempts;
	}
}
