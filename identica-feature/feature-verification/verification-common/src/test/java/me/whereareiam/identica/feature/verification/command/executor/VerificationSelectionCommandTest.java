package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * {@code /2fa disable} keeps the method to disable for the account until a code confirms it. A logged-in player has
 * no journey, so it stays out of the pipeline state that journeys own.
 */
@DisplayName("Verification Selection Command")
class VerificationSelectionCommandTest {
	private static final UUID ACCOUNT = UUID.randomUUID();

	private final Identity identity = mock(Identity.class);
	private final SessionService sessions = mock(SessionService.class);
	private final VerificationService verification = mock(VerificationService.class);
	private final VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
	private final VerificationResultRenderer renderer = mock(VerificationResultRenderer.class);
	private final VerificationMessages messages = new GeneratedVerificationMessages();
	private final VerificationSelectionCommand command = new VerificationSelectionCommand(
			messages,
			new GeneratedSessionMessages(),
			verification,
			renderer,
			challenges,
			sessions
	);

	@BeforeEach
	void logIn() {
		Optional<Session> session = Optional.of(Session.builder().uniqueId(ACCOUNT).providerId("credential").build());
		when(identity.getAccountUniqueId()).thenReturn(ACCOUNT);
		when(identity.getUniqueId()).thenReturn(UUID.randomUUID());
		when(sessions.findByConnection(any(UUID.class), any(SessionConnection.class))).thenReturn(CompletableFuture.completedFuture(session));
		when(sessions.findByUniqueId(ACCOUNT)).thenReturn(CompletableFuture.completedFuture(session));

		VerificationEnrollment enrollment = mock(VerificationEnrollment.class);
		when(enrollment.getMethodId()).thenReturn("totp");
		when(verification.findEnrollments(ACCOUNT)).thenReturn(List.of(enrollment));
	}

	@DisplayName("Keeps the method to disable for the account and asks for the confirming code")
	@Test
	void keepsTheMethodToDisableForTheAccount() {
		when(verification.resolveVerification(any())).thenReturn(VerificationResolutionResult.of(
				VerificationResolutionStatus.WAITING, "challenge", "totp", false, false));

		command.disable(identity, "totp");

		verify(challenges).putPendingDisable(eq(ACCOUNT), argThat(pending -> "totp".equals(pending.getMethodId())));
		verify(verification).resolveVerification(argThat(request -> ACCOUNT.equals(request.getUniqueId())
				&& "credential".equals(request.getProviderId()) && "disable-method".equals(request.getPurpose())));
		verify(renderer).presentDisablePrompt(identity, "totp");
	}

	@DisplayName("Asks for no code while too many wrong ones were entered")
	@Test
	void asksForNoCodeWhileLimited() {
		when(verification.resolveVerification(any())).thenReturn(VerificationResolutionResult.builder()
				.status(VerificationResolutionStatus.DENIED)
				.retryAfter(Duration.ofSeconds(90))
				.build());

		command.disable(identity, "totp");

		verify(identity).send(messages.tooManyWrongCodes(90));
		verify(challenges, never()).putPendingDisable(any(), any());
		verifyNoInteractions(renderer);
	}
}
