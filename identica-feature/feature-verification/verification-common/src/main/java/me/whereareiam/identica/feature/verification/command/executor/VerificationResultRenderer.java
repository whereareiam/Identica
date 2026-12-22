package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMethodNames;
import me.whereareiam.identica.feature.verification.model.VerificationDisableResult;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelectionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationDisableStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationEnrollmentStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationSelectionStatus;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.prompt.PromptService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.List;
import java.util.Objects;

/**
 * Tells a player what became of their verification command.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationResultRenderer {
	private final VerificationMessages messages;
	private final VerificationMethodNames methodNames;
	private final RecoveryCodesPresenter recoveryCodes;
	private final PromptService prompts;

	public void presentEnrollmentResult(@NotNull Identity identity, @NotNull VerificationEnrollmentResult<?> result) {
		VerificationEnrollmentStatus status = result.getStatus();
		if (status == null) return;

		String method = methodNames.of(result.getMethodId());
		switch (status) {
			case STARTED -> show(identity, result);
			case WAITING -> presentNextStep(identity, result);
			case ACTIVATED -> presentActivation(identity, method, result.getAutoSelectedProviderId());
			case NO_PENDING -> identity.send(messages.noPending());
			case UNKNOWN_METHOD -> identity.send(messages.method().unknown(method));
			case ALREADY_ENROLLED -> identity.send(messages.enrollment().alreadyEnrolled(method));
			case METHOD_UNAVAILABLE -> identity.send(messages.method().unavailable(method, provider(result.getProviderId())));
			case NOT_ALLOWED -> identity.send(messages.notAllowed());
			case INVALID -> identity.send(messages.invalidCode());
		}
	}

	public void presentSelectionResult(@NotNull Identity identity, @NotNull VerificationSelectionResult result) {
		VerificationSelectionStatus status = result.getStatus();
		if (status == null) return;

		String method = methodNames.of(result.getMethodId());
		String provider = provider(result.getProviderId());
		VerificationMessages.Selection selection = messages.selection();
		identity.send(switch (status) {
			case UPDATED -> selection.updated(method, provider);
			case ALREADY_SELECTED -> selection.alreadySelected(method, provider);
			case PROVIDER_NOT_FOUND -> selection.providerNotFound(provider);
			case PROVIDER_UNSUPPORTED -> selection.providerUnsupported(provider);
			case PROVIDER_VERIFICATION_DISABLED -> selection.providerDisabled(provider);
			case METHOD_NOT_ENROLLED -> messages.method().notEnrolled(method);
			case METHOD_DISABLED_FOR_PROVIDER -> selection.methodDisabled(method, provider);
			case NOT_ALLOWED -> messages.notAllowed();
		});
	}

	public void presentDisableResult(@NotNull Identity identity, @NotNull VerificationDisableResult result) {
		VerificationDisableStatus status = result.getStatus();
		if (status == null) return;

		String method = methodNames.of(result.getMethodId());
		identity.send(switch (status) {
			case DISABLED -> messages.method().disabled(method);
			case METHOD_NOT_ENROLLED -> messages.method().notEnrolled(method);
		});
	}

	public void presentDisablePrompt(@NotNull Identity identity, @NotNull String methodId) {
		identity.send(messages.method().confirmDisable(methodNames.of(methodId)));
	}

	private void presentNextStep(@NotNull Identity identity, @NotNull VerificationEnrollmentResult<?> result) {
		List<String> codes = result.getRecoveryCodes();
		if (codes == null || codes.isEmpty()) {
			show(identity, result);
			return;
		}

		recoveryCodes.present(identity, codes);
	}

	private void presentActivation(@NotNull Identity identity, @NotNull String method, @Nullable String selectedFor) {
		identity.send(messages.enrollment().enabled(method));
		if (selectedFor == null || selectedFor.isBlank()) return;

		identity.send(messages.selection().automatic(method, selectedFor));
	}

	private void show(@NotNull Identity identity, @NotNull VerificationEnrollmentResult<?> result) {
		VerificationProcessDisplay display = result.getDisplay();
		if (display == null)
			throw new IllegalStateException("Verification method " + result.getMethodId() + " did not provide enrollment display");

		if (display.getPrompt() != null) prompts.open(identity, display.getPrompt(), display.getMessages());
		else display.getMessages().forEach(identity::send);
	}

	private static @NotNull String provider(@Nullable String providerId) {
		return Objects.toString(providerId, "");
	}
}
