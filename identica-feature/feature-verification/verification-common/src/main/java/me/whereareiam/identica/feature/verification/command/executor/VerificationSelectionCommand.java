package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.suggestion.ProviderIdSuggestions;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.feature.verification.command.suggestion.VerificationMethodSuggestions;
import me.whereareiam.identica.feature.verification.model.VerificationDisablePendingState;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Singleton
public class VerificationSelectionCommand extends ProtectedActionCommand<Void> {
	private final VerificationMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationService verificationService;
	private final VerificationResultRenderer resultRenderer;
	private final VerificationChallengeStore challengeStore;
	private final SessionService sessionService;

	@Inject
	public VerificationSelectionCommand(
			VerificationMessages messages,
			SessionMessages sessionMessages,
			VerificationService verificationService,
			VerificationResultRenderer resultRenderer,
			VerificationChallengeStore challengeStore,
			SessionService sessionService
	) {
		super(verificationService);
		this.messages = messages;
		this.sessionMessages = sessionMessages;
		this.verificationService = verificationService;
		this.resultRenderer = resultRenderer;
		this.challengeStore = challengeStore;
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

	@Definition("verification-use")
	@Command("2fa use <provider> <method>")
	public void use(
			@NotNull Actor sender,
			@Argument(value = "provider", suggestions = ProviderIdSuggestions.KEY) String providerId,
			@Argument(value = "method", suggestions = VerificationMethodSuggestions.KEY) String methodId
	) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		if (requireCurrentSession(identity) == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		resultRenderer.presentSelectionResult(identity, verificationService.selectMethod(accountUniqueId, providerId, methodId));
	}

	@Definition("verification-disable")
	@Command("2fa disable <method>")
	public void disable(
			@NotNull Actor sender,
			@Argument(value = "method", suggestions = VerificationMethodSuggestions.KEY) String methodId
	) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		Session session = requireCurrentSession(identity);
		if (session == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		boolean enrolled = verificationService.findEnrollments(accountUniqueId).stream()
				.anyMatch(entry -> entry != null && methodId.equalsIgnoreCase(entry.getMethodId()));
		if (!enrolled) {
			resultRenderer.presentDisableResult(identity, verificationService.disableMethod(accountUniqueId, methodId));
			return;
		}

		challengeStore.putPendingDisable(accountUniqueId, new VerificationDisablePendingState(methodId, System.currentTimeMillis()));
		verificationService.resolveVerification(VerificationResolutionRequest.builder()
				.uniqueId(accountUniqueId)
				.providerId(session.getProviderId() != null ? session.getProviderId() : "")
				.purpose("disable-method")
				.build());

		resultRenderer.presentDisablePrompt(identity, methodId);
	}
}
