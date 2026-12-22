package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.feature.verification.command.suggestion.VerificationMethodSuggestions;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.interaction.SavedVerificationInteraction;
import me.whereareiam.identica.feature.verification.type.status.VerificationEnrollmentStatus;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Singleton
public class VerificationEnrollmentCommand extends ProtectedActionCommand<Void> {
	private final VerificationMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationService verificationService;
	private final VerificationResultRenderer resultRenderer;
	private final PromptService prompts;
	private final SessionService sessionService;

	@Inject
	public VerificationEnrollmentCommand(
			VerificationMessages messages,
			SessionMessages sessionMessages,
			VerificationService verificationService,
			VerificationResultRenderer resultRenderer,
			PromptService prompts,
			SessionService sessionService
	) {
		super(verificationService);
		this.messages = messages;
		this.sessionMessages = sessionMessages;
		this.verificationService = verificationService;
		this.resultRenderer = resultRenderer;
		this.prompts = prompts;
		this.sessionService = sessionService;
	}

	@Override
	protected @NotNull SessionService sessionService() {
		return sessionService;
	}

	@Override
	protected @NotNull Message sessionRequired() {
		return sessionMessages.required();
	}

	@Definition("verification-enroll")
	@Command("2fa enroll <method>")
	public void enroll(
			@NotNull Actor sender,
			@Argument(value = "method", suggestions = VerificationMethodSuggestions.KEY) String methodId
	) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		Session session = requireCurrentSession(identity);
		if (session == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		resultRenderer.presentEnrollmentResult(identity, verificationService.beginEnrollment(
				accountUniqueId,
				identity.getUsername(),
				session.getProviderId(),
				methodId
		));
	}

	@Definition("verification-enroll-confirm")
	@Command("2fa enroll confirm <input>")
	public void enrollConfirm(@NotNull Actor sender, @Argument("input") String input) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		VerificationEnrollmentResult result = verificationService.submitEnrollment(accountUniqueId, interaction(accountUniqueId, input));
		resultRenderer.presentEnrollmentResult(identity, result);
		if (!stillAsks(result.getStatus())) endEnrollmentPrompt(identity);
	}

	@Definition("verification-enroll-cancel")
	@Command("2fa enroll cancel")
	public void cancel(@NotNull Actor sender) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		if (verificationService.cancelPendingEnrollment(accountUniqueId)) {
			identity.send(messages.enrollment().cancelled());
			endEnrollmentPrompt(identity);
			return;
		}

		identity.send(messages.noPending());
	}

	/**
	 * Tells whether an enrollment still waits for the player after a confirmation, so its prompt stays open: it just
	 * started, waits for the next input, or the code was wrong.
	 */
	private static boolean stillAsks(@Nullable VerificationEnrollmentStatus status) {
		return status == VerificationEnrollmentStatus.STARTED
				|| status == VerificationEnrollmentStatus.WAITING
				|| status == VerificationEnrollmentStatus.INVALID;
	}

	private void endEnrollmentPrompt(@NotNull Identity identity) {
		if (identity.getConnectionUniqueId() == null) return;

		prompts.end(identity.getConnectionUniqueId(), VerificationPrompts.ENROLLMENT_CODE);
	}

	private VerificationInteraction interaction(@NotNull UUID uniqueId, @NotNull String input) {
		if ("saved".equalsIgnoreCase(input.trim()))
			return SavedVerificationInteraction.builder()
					.subjectUniqueId(uniqueId)
					.build();

		return CodeVerificationInteraction.builder()
				.subjectUniqueId(uniqueId)
				.code(input)
				.build();
	}
}
