package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationEnrollmentStatus;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Verification Enrollment Command")
class VerificationEnrollmentCommandTest {
	private final UUID accountUniqueId = UUID.randomUUID();
	private final TestIdentity player = new TestIdentity(UUID.randomUUID(), accountUniqueId, "PlayerOne");
	private final VerificationMessages messages = new GeneratedVerificationMessages();
	private final VerificationService verification = mock(VerificationService.class);
	private final VerificationResultRenderer renderer = mock(VerificationResultRenderer.class);
	private final PromptService prompts = mock(PromptService.class);
	private final VerificationEnrollmentCommand command = new VerificationEnrollmentCommand(
			messages,
			new GeneratedSessionMessages(),
			verification,
			renderer,
			prompts,
			mock(SessionService.class)
	);

	@DisplayName("Keeps the prompt open while the enrollment waits for the player")
	@ParameterizedTest(name = "{0}")
	@EnumSource(value = VerificationEnrollmentStatus.class, names = {"STARTED", "WAITING", "INVALID"})
	void keepsThePromptOpen(VerificationEnrollmentStatus status) {
		VerificationEnrollmentResult<?> result = confirm(status);

		verify(renderer).presentEnrollmentResult(player, result);
		verifyNoInteractions(prompts);
	}

	@DisplayName("Ends the prompt once the enrollment no longer waits for the player")
	@ParameterizedTest(name = "{0}")
	@EnumSource(value = VerificationEnrollmentStatus.class, names = {"STARTED", "WAITING", "INVALID"}, mode = EnumSource.Mode.EXCLUDE)
	void endsThePrompt(VerificationEnrollmentStatus status) {
		VerificationEnrollmentResult<?> result = confirm(status);

		verify(renderer).presentEnrollmentResult(player, result);
		verify(prompts).end(player.getConnectionUniqueId(), VerificationPrompts.ENROLLMENT_CODE);
	}

	@DisplayName("Tells that a pending enrollment was cancelled and ends its prompt")
	@Test
	void cancelsAPendingEnrollment() {
		when(verification.cancelPendingEnrollment(accountUniqueId)).thenReturn(true);

		command.cancel(player);

		assertEquals(List.of(messages.enrollment().cancelled()), player.getSent());
		verify(prompts).end(player.getConnectionUniqueId(), VerificationPrompts.ENROLLMENT_CODE);
	}

	@DisplayName("Tells that nothing is pending when there is no enrollment to cancel")
	@Test
	void hasNothingToCancel() {
		command.cancel(player);

		assertEquals(List.of(messages.noPending()), player.getSent());
		verifyNoInteractions(prompts);
	}

	private VerificationEnrollmentResult<?> confirm(VerificationEnrollmentStatus status) {
		VerificationEnrollmentResult<?> result = VerificationEnrollmentResult.builder().status(status).methodId("totp").build();
		doReturn(result).when(verification).submitEnrollment(eq(accountUniqueId), any());

		command.enrollConfirm(player, "123456");
		return result;
	}
}
