package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.VerificationMethodNames;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.type.status.VerificationEnrollmentStatus;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Verification Result Renderer")
class VerificationResultRendererTest {
	private static final Message STARTED = Message.of("test.started");
	private static final Message SENT = Message.of("test.sent").with("maskedEmail", "j***@example.com");

	private final VerificationMessages messages = new GeneratedVerificationMessages();
	private final VerificationRegistry methods = mock(VerificationRegistry.class);
	private final RecoveryCodesPresenter recoveryCodes = mock(RecoveryCodesPresenter.class);
	private final PromptService prompts = mock(PromptService.class);
	private final TestIdentity player = new TestIdentity(UUID.randomUUID(), UUID.randomUUID(), "PlayerOne");
	private final VerificationResultRenderer renderer = new VerificationResultRenderer(
			messages,
			new VerificationMethodNames(methods),
			recoveryCodes,
			prompts
	);

	@BeforeEach
	void registerMail() {
		VerificationMethod mail = mock(VerificationMethod.class);
		when(mail.descriptor()).thenReturn(VerificationMethodDescriptor.builder().id("mail").displayName("Email").build());
		when(methods.find("mail")).thenReturn(Optional.of(mail));
	}

	@DisplayName("Shows the texts a method starts its enrollment with, in order")
	@Test
	void showsTheTextsOfTheMethod() {
		renderer.presentEnrollmentResult(player, started(VerificationProcessDisplay.of(STARTED, SENT)));

		assertEquals(List.of(STARTED, SENT), player.getSent());
		verifyNoInteractions(prompts);
	}

	@DisplayName("Opens the prompt a method starts its enrollment with, which shows its texts")
	@Test
	void opensThePromptOfTheMethod() {
		renderer.presentEnrollmentResult(player, started(VerificationProcessDisplay.asking(VerificationPrompts.ENROLLMENT_CODE, STARTED, SENT)));

		verify(prompts).open(player, VerificationPrompts.ENROLLMENT_CODE, List.of(STARTED, SENT));
		assertEquals(List.of(), player.getSent());
	}

	@DisplayName("Fails fast when enrollment display is missing")
	@Test
	void failsFastWhenEnrollmentDisplayMissing() {
		IllegalStateException error = assertThrows(IllegalStateException.class, () -> renderer.presentEnrollmentResult(player, started(null)));

		assertEquals("Verification method mail did not provide enrollment display", error.getMessage());
	}

	@DisplayName("Shows nothing and does not fail when the enrollment display has no text")
	@Test
	void emptyEnrollmentDisplayShowsNothing() {
		assertDoesNotThrow(() -> renderer.presentEnrollmentResult(player, started(VerificationProcessDisplay.of())));

		assertEquals(List.of(), player.getSent());
	}

	@DisplayName("Presents the recovery codes of a method that hands some out")
	@Test
	void presentsRecoveryCodes() {
		renderer.presentEnrollmentResult(player, VerificationEnrollmentResult.builder()
				.status(VerificationEnrollmentStatus.WAITING)
				.methodId("mail")
				.recoveryCodes(List.of("AAAA", "BBBB"))
				.build());

		verify(recoveryCodes).present(player, List.of("AAAA", "BBBB"));
		assertEquals(List.of(), player.getSent());
	}

	@DisplayName("Names the enabled method as players know it, and the provider it was selected for")
	@Test
	void namesTheEnabledMethod() {
		renderer.presentEnrollmentResult(player, VerificationEnrollmentResult.builder()
				.status(VerificationEnrollmentStatus.ACTIVATED)
				.methodId("mail")
				.autoSelectedProviderId("credential")
				.build());

		assertEquals(List.of(messages.enrollment().enabled("Email"), messages.selection().automatic("Email", "credential")), player.getSent());
	}

	private static VerificationEnrollmentResult<?> started(VerificationProcessDisplay display) {
		return VerificationEnrollmentResult.builder()
				.status(VerificationEnrollmentStatus.STARTED)
				.methodId("mail")
				.display(display)
				.build();
	}
}
