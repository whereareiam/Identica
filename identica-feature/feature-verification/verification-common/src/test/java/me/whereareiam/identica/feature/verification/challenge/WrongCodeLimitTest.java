package me.whereareiam.identica.feature.verification.challenge;

import lombok.NoArgsConstructor;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.process.VerificationChallengeProcess;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.address.AccountAddressService;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Codes entered through two proxies that share nothing but the database. A challenge is started for every code, as
 * reconnecting or typing the command again does.
 */
@DisplayName("Wrong Code Limit")
class WrongCodeLimitTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final String HOME = "203.0.113.24";
	private static final String ELSEWHERE = "198.51.100.7";
	private static final String LOGIN = "authentication";
	private static final String RIGHT = "right";
	private static final String WRONG = "wrong";

	private final AtomicLong now = new AtomicLong(1_000_000_000L);
	private final AttemptMemory database = new AttemptMemory();
	private final VerificationSettings settings = new VerificationDefaults().supply(new VerificationSettings());
	private final VerificationMethod method = mock(VerificationMethod.class);
	private final Proxy first = new Proxy();
	private final Proxy second = new Proxy();

	@BeforeEach
	@SuppressWarnings("unchecked")
	void prepareMethod() {
		VerificationChallengeProcess<ExampleState> process = mock(VerificationChallengeProcess.class);
		when(method.descriptor()).thenReturn(VerificationMethodDescriptor.builder().id("example").build());
		doReturn(process).when(method).challenge();
		when(process.stateType()).thenReturn(ExampleState.class);
		when(process.start(any())).thenAnswer(call -> VerificationChallengeResult.waiting(new ExampleState(), null));
		when(process.submit(any(), any(), any())).thenAnswer(call -> {
			String code = call.<CodeVerificationInteraction>getArgument(2).getCode();
			if (code.isBlank()) return VerificationChallengeResult.waiting(new ExampleState(), null);
			if (code.equals(RIGHT)) return VerificationChallengeResult.verified(new ExampleState());

			return VerificationChallengeResult.<ExampleState>builder().status(VerificationChallengeStatus.INVALID).state(new ExampleState()).build();
		});
	}

	@Test
	@DisplayName("Counts the wrong codes of every protected action together, on every proxy")
	void countsEveryActionTogether() {
		assertEquals(VerificationChallengeStatus.INVALID, first.enters(WRONG, "social-unlink", null));
		assertEquals(VerificationChallengeStatus.INVALID, second.enters(WRONG, "disable-method", null));
		assertEquals(VerificationChallengeStatus.INVALID, first.enters(WRONG, "migration-confirm", null));
		assertEquals(VerificationChallengeStatus.INVALID, second.enters(WRONG, "social-unlink", null));
		assertEquals(VerificationChallengeStatus.LIMITED, first.enters(WRONG, "social-unlink", null));

		assertEquals(VerificationChallengeStatus.LIMITED, second.enters(RIGHT, "migration-confirm", null));
		assertEquals(Duration.ofMinutes(10), second.start("disable-method", null).getRetryAfter());
	}

	@Test
	@DisplayName("Takes codes again after the period")
	void takesCodesAgainAfterThePeriod() {
		for (int i = 0; i < 5; i++) first.enters(WRONG, "disable-method", null);
		now.addAndGet(Duration.ofMinutes(10).toMillis());

		assertEquals(VerificationChallengeStatus.VERIFIED, second.enters(RIGHT, "disable-method", null));
	}

	@Test
	@DisplayName("Refuses the right code in a challenge that already waited when the limit was reached")
	void refusesTheRightCodeInAWaitingChallenge() {
		first.start("disable-method", null);
		for (int i = 0; i < 5; i++) second.enters(WRONG, "disable-method", null);

		assertTrue(first.isLimited());
		assertEquals(VerificationChallengeStatus.LIMITED, first.submits(RIGHT));
		verify(first.challenges, never()).clear(any());
	}

	@Test
	@DisplayName("Lets the owner log in, whatever is entered in the game or from another address")
	void letsTheOwnerLogIn() {
		for (int i = 0; i < 6; i++) first.enters(WRONG, "disable-method", null);
		for (int i = 0; i < 6; i++) second.enters(WRONG, LOGIN, ELSEWHERE);

		assertEquals(VerificationChallengeStatus.LIMITED, first.enters(RIGHT, LOGIN, ELSEWHERE));
		assertEquals(VerificationChallengeStatus.VERIFIED, first.enters(RIGHT, LOGIN, HOME));
	}

	@Test
	@DisplayName("Does not limit protected actions because of wrong codes at login")
	void keepsActionsApartFromLogins() {
		for (int i = 0; i < 6; i++) first.enters(WRONG, LOGIN, HOME);

		assertEquals(VerificationChallengeStatus.VERIFIED, first.enters(RIGHT, "disable-method", null));
	}

	@Test
	@DisplayName("Ends the login whose wrong code reaches the limit")
	void endsTheLogin() {
		for (int i = 0; i < 4; i++) second.enters(WRONG, LOGIN, HOME);

		first.start(LOGIN, HOME);
		assertEquals(VerificationChallengeStatus.LIMITED, first.submits(WRONG));

		verify(first.challenges).clear(first.waiting);
	}

	@Test
	@DisplayName("Starts anew after the right code and counts no blank one")
	void startsAnewAfterTheRightCode() {
		for (int i = 0; i < 4; i++) first.enters(WRONG, "disable-method", null);
		for (int i = 0; i < 6; i++) assertEquals(VerificationChallengeStatus.WAITING, first.enters(" ", "disable-method", null));
		assertEquals(VerificationChallengeStatus.VERIFIED, first.enters(RIGHT, "disable-method", null));

		for (int i = 0; i < 4; i++) assertEquals(VerificationChallengeStatus.INVALID, first.enters(WRONG, "disable-method", null));
	}

	@Test
	@DisplayName("Takes any number of wrong codes when turned off")
	void canBeTurnedOff() {
		settings.getWrongCodes().setMaxAttempts(0);

		for (int i = 0; i < 20; i++) assertEquals(VerificationChallengeStatus.INVALID, first.enters(WRONG, "disable-method", null));

		assertFalse(first.isLimited());
	}

	/**
	 * A proxy with its own waiting challenges.
	 */
	private final class Proxy {
		private final VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
		private final VerificationChallengeLifecycle lifecycle;
		private PendingVerificationChallenge waiting;

		private Proxy() {
			VerificationPersistenceService persistence = mock(VerificationPersistenceService.class);
			when(persistence.findEnrollments(ALICE)).thenReturn(List.of(VerificationEnrollment.builder().uniqueId(ALICE).methodId("example").build()));
			VerificationStateCodec states = mock(VerificationStateCodec.class);
			when(states.encode(any())).thenReturn("{}");
			when(states.decode("{}", ExampleState.class)).thenReturn(new ExampleState());
			VerificationRegistry methods = mock(VerificationRegistry.class);
			when(methods.find("example")).thenReturn(Optional.of(method));
			AccountAddressService addresses = mock(AccountAddressService.class);
			when(addresses.groupOf(any())).thenAnswer(call -> Optional.ofNullable(call.getArgument(0)));
			doAnswer(call -> waiting = call.getArgument(0)).when(challenges).put(any());

			lifecycle = new VerificationChallengeLifecycle(persistence, challenges, states, methods, () -> settings, mock(EventManager.class),
					new WrongCodeLimit(new DefaultAttempts(database, now::get), addresses, () -> settings));
		}

		private VerificationChallengeStatus enters(String code, String purpose, @Nullable String address) {
			VerificationChallengeResult<?> started = start(purpose, address);

			return started.getStatus() == VerificationChallengeStatus.WAITING ? submits(code) : started.getStatus();
		}

		private VerificationChallengeResult<?> start(String purpose, @Nullable String address) {
			return lifecycle.startChallenge(VerificationResolutionRequest.builder()
					.uniqueId(ALICE)
					.providerId("credential")
					.purpose(purpose)
					.address(address)
					.build(), List.of(), method, true);
		}

		private VerificationChallengeStatus submits(String code) {
			when(challenges.find(waiting.getChallengeId())).thenReturn(Optional.of(waiting));

			return lifecycle.submitChallengeInteraction(waiting.getChallengeId(),
					CodeVerificationInteraction.builder().subjectUniqueId(ALICE).code(code).build()).getStatus();
		}

		private boolean isLimited() {
			return lifecycle.isLimited(waiting);
		}
	}

	@NoArgsConstructor
	private static final class ExampleState implements VerificationChallengeState {
	}
}
