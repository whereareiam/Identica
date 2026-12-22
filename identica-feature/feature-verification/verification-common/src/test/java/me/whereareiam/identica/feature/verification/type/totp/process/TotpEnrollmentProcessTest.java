package me.whereareiam.identica.feature.verification.type.totp.process;

import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentContext;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.interaction.SavedVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessContext;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessResult;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessTransition;
import me.whereareiam.identica.feature.verification.recovery.DefaultVerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.type.totp.TotpClock;
import me.whereareiam.identica.feature.verification.type.totp.TotpCodec;
import me.whereareiam.identica.feature.verification.type.totp.state.TotpEnrollmentState;
import me.whereareiam.identica.feature.verification.type.totp.step.TotpConfirmCodeStep;
import me.whereareiam.identica.feature.verification.type.totp.step.TotpConfirmSavedStep;
import me.whereareiam.identica.feature.verification.type.totp.step.TotpSetupStep;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class TotpEnrollmentProcessTest {
	private static final Instant NOW = Instant.parse("2026-10-12T12:00:00Z");
	private static final TotpClock CLOCK = new TotpClock(InstantSource.fixed(NOW));
	private static final String QR_CODE = "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=";

	private final VerificationMessages messages = new GeneratedVerificationMessages();

	@Test
	void startStoresNextCursorAfterSetupStep() {
		VerificationSettings verification = verification();
		TotpEnrollmentProcess process = process(verification);

		VerificationEnrollmentResult<TotpEnrollmentState> result = process.start(context(UUID.randomUUID(), null));

		assertEquals("totp-confirm-code", result.getState().getStepId());
		assertNotNull(result.getDisplay());
		assertEquals(VerificationPrompts.ENROLLMENT_CODE, result.getDisplay().getPrompt());
		assertEquals(List.of(setup(result.getState())), result.getDisplay().getMessages());
	}

	@Test
	void invalidCodeStaysOnConfirmCodeStep() {
		VerificationSettings verification = verification();
		TotpEnrollmentProcess process = process(verification);
		UUID subjectUniqueId = UUID.randomUUID();
		VerificationEnrollmentResult<TotpEnrollmentState> started = process.start(context(subjectUniqueId, null));
		TotpEnrollmentState state = started.getState();

		VerificationEnrollmentResult<TotpEnrollmentState> result = process.submit(
				context(subjectUniqueId, state),
				state,
				CodeVerificationInteraction.builder()
						.subjectUniqueId(subjectUniqueId)
						.code("bad")
						.build()
		);

		assertEquals("totp-confirm-code", result.getState().getStepId());
		assertEquals(state.getSecret(), result.getState().getSecret());
		assertTrue(result.getState().getRecoveryCodes().isEmpty());
		assertFalse(result.getState().isVerified());
	}

	@Test
	void validCodeAdvancesToSavedConfirmation() {
		VerificationSettings verification = verification();
		TotpEnrollmentProcess process = process(verification);
		UUID subjectUniqueId = UUID.randomUUID();
		VerificationEnrollmentResult<TotpEnrollmentState> started = process.start(context(subjectUniqueId, null));
		TotpEnrollmentState state = started.getState();
		String code = TotpCodec.code(
				state.getSecret(),
				TotpCodec.timeStep(NOW, verification.getTotp().periodSeconds()),
				verification.getTotp().getDigits()
		);

		VerificationEnrollmentResult<TotpEnrollmentState> result = process.submit(
				context(subjectUniqueId, state),
				state,
				CodeVerificationInteraction.builder()
						.subjectUniqueId(subjectUniqueId)
						.code(code)
						.build()
		);

		assertEquals("totp-confirm-saved", result.getState().getStepId());
		assertTrue(result.getState().isVerified());
		assertFalse(result.getState().getRecoveryCodes().isEmpty());
		assertEquals(TotpCodec.timeStep(NOW, verification.getTotp().periodSeconds()), result.getState().acceptedCounter());
	}

	@Test
	void savedConfirmationCompletesWithoutChangingCursor() {
		VerificationSettings verification = verification();
		TotpEnrollmentProcess process = process(verification);
		UUID subjectUniqueId = UUID.randomUUID();
		VerificationEnrollmentResult<TotpEnrollmentState> started = process.start(context(subjectUniqueId, null));
		TotpEnrollmentState confirmedCodeState = confirmCode(process, verification, subjectUniqueId, started.getState());

		VerificationEnrollmentResult<TotpEnrollmentState> result = process.submit(
				context(subjectUniqueId, confirmedCodeState),
				confirmedCodeState,
				SavedVerificationInteraction.builder()
						.subjectUniqueId(subjectUniqueId)
						.build()
		);

		assertEquals("totp-confirm-saved", result.getState().getStepId());
		assertTrue(result.getState().isVerified());
		assertFalse(result.getState().getRecoveryCodes().isEmpty());
		assertEquals(TotpCodec.timeStep(NOW, verification.getTotp().periodSeconds()), result.getState().acceptedCounter());
	}

	@Test
	void gotoTransitionJumpsToExplicitStep() {
		VerificationSettings verification = verification();
		TotpSetupStep setupStep = new TotpSetupStep(() -> verification, messages);
		TotpConfirmSavedStep confirmSavedStep = new TotpConfirmSavedStep();
		TotpEnrollmentProcess process = new TotpEnrollmentProcess(
				setupStep,
				new RedirectingConfirmCodeStep(verification, confirmSavedStep.id()),
				confirmSavedStep
		);
		UUID subjectUniqueId = UUID.randomUUID();
		VerificationEnrollmentResult<TotpEnrollmentState> started = process.start(context(subjectUniqueId, null));
		TotpEnrollmentState state = started.getState();
		String startedStepId = state.getStepId();

		VerificationEnrollmentResult<TotpEnrollmentState> result = process.submit(
				context(subjectUniqueId, state),
				state,
				CodeVerificationInteraction.builder()
						.subjectUniqueId(subjectUniqueId)
						.code("ignored")
						.build()
		);

		assertNotEquals(startedStepId, result.getState().getStepId());
		assertEquals("totp-confirm-saved", result.getState().getStepId());
	}

	private @NotNull TotpEnrollmentState confirmCode(
			@NotNull TotpEnrollmentProcess process,
			@NotNull VerificationSettings verification,
			@NotNull UUID subjectUniqueId,
			@NotNull TotpEnrollmentState state
	) {
		String code = TotpCodec.code(
				state.getSecret(),
				TotpCodec.timeStep(NOW, verification.getTotp().periodSeconds()),
				verification.getTotp().getDigits()
		);
		return process.submit(
				context(subjectUniqueId, state),
				state,
				CodeVerificationInteraction.builder()
						.subjectUniqueId(subjectUniqueId)
						.code(code)
						.build()
		).getState();
	}

	private static @NotNull VerificationRecoveryCodes recoveryCodes(@NotNull VerificationSettings verification) {
		return new DefaultVerificationRecoveryCodes(() -> verification, mock(VerificationPersistenceService.class));
	}

	private @NotNull TotpEnrollmentProcess process(@NotNull VerificationSettings verification) {
		return new TotpEnrollmentProcess(
				new TotpSetupStep(() -> verification, messages),
				new TotpConfirmCodeStep(() -> verification, recoveryCodes(verification), CLOCK),
				new TotpConfirmSavedStep()
		);
	}

	private @NotNull VerificationEnrollmentContext<TotpEnrollmentState> context(
			@NotNull UUID subjectUniqueId,
			TotpEnrollmentState state
	) {
		return VerificationEnrollmentContext.<TotpEnrollmentState>builder()
				.enrollmentId("enrollment")
				.subjectUniqueId(subjectUniqueId)
				.username("player")
				.methodId("totp")
				.providerId("auth")
				.state(state)
				.build();
	}

	private @NotNull VerificationSettings verification() {
		return new VerificationDefaults().supply(new VerificationSettings());
	}

	private @NotNull Message setup(@NotNull TotpEnrollmentState state) {
		Value.Link qrCode = Value.Link.openUrl(QR_CODE + URLEncoder.encode(state.getUri(), StandardCharsets.UTF_8));

		return messages.totp().setup(state.getSecret(), Value.linked(Value.nested(messages.totp().openQrCode()), qrCode));
	}

	private static final class RedirectingConfirmCodeStep extends TotpConfirmCodeStep {
		private final @NotNull String targetStepId;

		private RedirectingConfirmCodeStep(@NotNull VerificationSettings verification, @NotNull String targetStepId) {
			super(() -> verification, recoveryCodes(verification), CLOCK);
			this.targetStepId = targetStepId;
		}

		@Override
		public @NotNull VerificationProcessResult<TotpEnrollmentState> submit(
				@NotNull VerificationProcessContext<TotpEnrollmentState> context,
				@NotNull CodeVerificationInteraction interaction
		) {
			return VerificationProcessResult.waiting(
					context.getState(),
					VerificationProcessTransition.goTo(targetStepId)
			);
		}
	}
}
