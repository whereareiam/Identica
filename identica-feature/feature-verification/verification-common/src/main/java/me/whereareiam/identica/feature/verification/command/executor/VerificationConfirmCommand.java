package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.annotation.AvailableWhilePending;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.feature.verification.model.VerificationDisablePendingState;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Singleton
public class VerificationConfirmCommand extends ProtectedActionCommand<Void> {
	private final VerificationMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationService verificationService;
	private final VerificationChallengeStore challengeStore;
	private final VerificationResultRenderer resultRenderer;
	private final SessionService sessionService;

	@Inject
	public VerificationConfirmCommand(
			VerificationMessages messages,
			SessionMessages sessionMessages,
			VerificationService verificationService,
			VerificationChallengeStore challengeStore,
			VerificationResultRenderer resultRenderer,
			SessionService sessionService
	) {
		super(verificationService);
		this.messages = messages;
		this.sessionMessages = sessionMessages;
		this.verificationService = verificationService;
		this.challengeStore = challengeStore;
		this.resultRenderer = resultRenderer;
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

	@AvailableWhilePending
	@Definition("verification-confirm")
	@Command("2fa confirm <input>")
	public void confirm(@NotNull Actor sender, @Argument("input") String input) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;

		if (submitProtectedAction(identity, input))
			return;

		submitChallenge(identity, input);
	}

	private boolean submitProtectedAction(@NotNull Identity identity, @NotNull String input) {
		UUID accountUniqueId = identity.getAccountUniqueId();
		if (accountUniqueId == null) return false;

		VerificationDisablePendingState pendingDisable = challengeStore.findPendingDisable(accountUniqueId).orElse(null);
		if (pendingDisable == null) return false;

		StepUpResult result = confirmStepUp(accountUniqueId, input, "disable-method");
		switch (result.getStatus()) {
			case INVALID_CODE -> identity.send(messages.invalidCode());
			case CURRENT_SESSION_REQUIRED -> identity.send(messages.sessionRequired());
			case SELECTION_REQUIRED -> identity.send(messages.selection().required());
			case VERIFIED -> disable(identity, accountUniqueId, pendingDisable.getMethodId());
		}

		return true;
	}

	private void disable(@NotNull Identity identity, @NotNull UUID accountUniqueId, @NotNull String methodId) {
		challengeStore.clearPendingDisable(accountUniqueId);
		if (methodId.isBlank()) {
			identity.send(messages.noPending());
			return;
		}

		resultRenderer.presentDisableResult(identity, verificationService.disableMethod(accountUniqueId, methodId));
	}

	/**
	 * Answers the waiting login with the code. The pipeline takes it in the connection's turn, after every earlier run
	 * has finished, so a code typed before its prompt waits for the run that shows the prompt.
	 */
	private void submitChallenge(@NotNull Identity identity, @NotNull String code) {
		boolean waited = verificationService.answerLogin(identity, CodeVerificationInteraction.builder()
				.subjectUniqueId(identity.getAccountUniqueId() != null ? identity.getAccountUniqueId() : identity.getUniqueId())
				.code(code)
				.build()).toCompletableFuture().join();
		if (!waited) identity.send(messages.noPending());
	}
}
