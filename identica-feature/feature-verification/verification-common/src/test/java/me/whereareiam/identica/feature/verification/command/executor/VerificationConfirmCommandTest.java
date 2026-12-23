package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.model.VerificationDisablePendingState;
import me.whereareiam.identica.feature.verification.model.VerificationDisableResult;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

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
	private final VerificationMessages messages = new GeneratedVerificationMessages();

	@BeforeEach
	void connectedPlayer() {
		when(identity.getAccountUniqueId()).thenReturn(accountUniqueId);
		when(challenges.findPendingDisable(any())).thenReturn(Optional.empty());
	}

	@DisplayName("Answers the waiting login with the typed code")
	@Test
	void answersTheWaitingLogin() {
		answers(true);

		confirm("123456");

		verify(verification).answerLogin(eq(identity), argThat(interaction -> interaction instanceof CodeVerificationInteraction code
				&& "123456".equals(code.getCode()) && accountUniqueId.equals(code.getSubjectUniqueId())));
		verify(identity, never()).send(any(Message.class));
	}

	@DisplayName("Shows the no-pending message when no login waited for the code")
	@Test
	void showsNoPendingWhenDeclined() {
		answers(false);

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
		verify(verification, never()).answerLogin(any(), any());
	}

	@DisplayName("Keeps the method when too many codes were wrong, and says how long to wait")
	@Test
	void keepsTheMethodWhileLimited() {
		when(challenges.findPendingDisable(accountUniqueId))
				.thenReturn(Optional.of(new VerificationDisablePendingState("totp", 1234L)));
		when(sessions.findByUniqueId(accountUniqueId))
				.thenReturn(CompletableFuture.completedFuture(Optional.of(Session.builder().uniqueId(accountUniqueId).providerId("credential").build())));
		doReturn(VerificationChallengeResult.limited(Duration.ofSeconds(90)))
				.when(verification).submitChallenge(eq(accountUniqueId), eq("credential"), eq("disable-method"), any());

		confirm("123456");

		verify(identity).send(messages.tooManyWrongCodes(90));
		verify(verification, never()).disableMethod(any(), any());
	}

	private void answers(boolean waited) {
		when(verification.answerLogin(any(), any())).thenReturn(CompletableFuture.completedFuture(waited));
	}

	private void confirm(String code) {
		new VerificationConfirmCommand(
				messages,
				new GeneratedSessionMessages(),
				verification,
				challenges,
				renderer,
				sessions
		).confirm(identity, code);
	}
}
