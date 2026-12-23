package me.whereareiam.identica.feature.verification.resolution;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.VerificationPolicyResolver;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeLifecycle;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelection;
import me.whereareiam.identica.feature.verification.type.UnavailableSelectionPolicy;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.provider.ProviderManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationRequirementResolver {
	private final VerificationPersistenceService persistenceService;
	private final VerificationChallengeStore challengeStore;
	private final VerificationPolicyResolver policyResolver;
	private final VerificationRegistry methodRegistry;
	private final ProviderManager providerManager;
	private final VerificationChallengeLifecycle challengeLifecycle;
	private final VerificationMessages messages;

	public @NotNull VerificationResolutionResult resolveVerification(@NotNull VerificationResolutionRequest request) {
		VerificationResolutionResult rejected = submitInteraction(request);
		if (rejected != null) return rejected;

		String providerId = request.getProviderId();
		VerificationPolicyResolver.ResolvedProviderPolicy providerPolicy = policyResolver.resolveProviderPolicy(providerId);
		if (!supportsVerification(providerId))
			return VerificationResolutionResult.of(VerificationResolutionStatus.SKIPPED, null, null, false, false);
		if (providerPolicy == null || !providerPolicy.enabled())
			return VerificationResolutionResult.of(VerificationResolutionStatus.SKIPPED, null, null, false, false);

		if (challengeStore.consumeVerified(request.getUniqueId(), providerId, request.getPurpose()))
			return VerificationResolutionResult.of(
						VerificationResolutionStatus.SATISFIED,
						null,
						null,
					providerPolicy.required(),
					false
			);

		VerificationSelection selection = persistenceService.findSelection(request.getUniqueId(), providerId).orElse(null);
		if (selection == null || selection.getMethodId() == null || selection.getMethodId().isBlank()) {
			VerificationResolutionStatus status = providerPolicy.required()
					? VerificationResolutionStatus.DENIED
					: VerificationResolutionStatus.SKIPPED;
			return VerificationResolutionResult.of(status, null, null, providerPolicy.required(), false);
		}

		VerificationPolicyResolver.ResolvedMethodPolicy methodPolicy =
				policyResolver.resolveMethodPolicy(providerId, selection.getMethodId());
		if (methodPolicy == null || !methodPolicy.enabled())
			return handleResolutionUnavailable(
					request.getUniqueId(),
					providerId,
					selection.getMethodId(),
					providerPolicy,
					methodPolicy
			);

		List<VerificationEnrollment> enrollments = persistenceService.findEnrollments(request.getUniqueId()).stream()
				.filter(enrollment -> enrollment != null && selection.getMethodId().equalsIgnoreCase(enrollment.getMethodId()))
				.toList();
		if (enrollments.isEmpty())
			return handleResolutionUnavailable(
					request.getUniqueId(),
					providerId,
					selection.getMethodId(),
					providerPolicy,
					methodPolicy
			);

		VerificationMethod method = methodRegistry.find(selection.getMethodId()).orElse(null);
		if (method == null)
			return handleResolutionUnavailable(
					request.getUniqueId(),
					providerId,
					selection.getMethodId(),
					providerPolicy,
					methodPolicy
			);

		PendingVerificationChallenge existing = challengeStore.findActive(
				request.getUniqueId(),
				providerId,
				request.getPurpose()
		).orElse(null);
		if (existing != null && isAskedOn(existing, request) && !challengeLifecycle.isLimited(existing))
			return VerificationResolutionResult.builder()
					.status(VerificationResolutionStatus.WAITING)
					.challengeId(existing.getChallengeId())
					.methodId(existing.getMethodId())
					.required(methodPolicy.required())
					.display(existing.getDisplay())
					.build();

		VerificationChallengeResult<?> challenge = challengeLifecycle.startChallenge(request, enrollments, method, methodPolicy.required());

		return VerificationResolutionResult.builder()
				.status(toResolutionStatus(challenge.getStatus()))
				.challengeId(challenge.getChallengeId())
				.methodId(challenge.getMethodId())
				.required(challenge.isRequired())
				.recoveryCodeUsed(challenge.isRecoveryCodeUsed())
				.display(challenge.getRetryAfter() != null ? limited(challenge.getRetryAfter()) : challenge.getDisplay())
				.retryAfter(challenge.getRetryAfter())
				.build();
	}

	/**
	 * Submits the request's interaction to the active challenge.
	 *
	 * @return the result when the requirement stays unresolved, or {@code null} when it may be resolved further
	 */
	private @Nullable VerificationResolutionResult submitInteraction(@NotNull VerificationResolutionRequest request) {
		VerificationInteraction interaction = request.getInteraction();
		if (interaction == null) return null;

		PendingVerificationChallenge active = challengeStore.findActive(request.getUniqueId(), request.getProviderId(), request.getPurpose()).orElse(null);
		VerificationChallengeResult<?> result = active != null && !isAskedOn(active, request)
				? VerificationChallengeResult.of(VerificationChallengeStatus.EXPIRED, null, null, request.getProviderId(), false)
				: challengeLifecycle.submitChallengeInteraction(request.getUniqueId(), request.getProviderId(), request.getPurpose(), interaction);
		Logger.debug(
				"Verification interaction submitted uniqueId=%s provider=%s status=%s challenge=%s method=%s interaction=%s",
				request.getUniqueId(),
				request.getProviderId(),
				result.getStatus(),
				result.getChallengeId(),
				result.getMethodId(),
				interaction.getClass().getSimpleName()
		);
		if (result.getStatus() == VerificationChallengeStatus.VERIFIED) return null;

		boolean limited = result.getRetryAfter() != null;
		boolean refused = limited || result.getStatus() == VerificationChallengeStatus.DENIED;
		VerificationProcessDisplay display = limited ? limited(result.getRetryAfter()) : result.getDisplay();

		return VerificationResolutionResult.builder()
				.status(refused ? VerificationResolutionStatus.DENIED : VerificationResolutionStatus.REJECTED)
				.challengeId(result.getChallengeId())
				.methodId(result.getMethodId())
				.required(result.isRequired())
				.rejection(refused ? null : result.getStatus())
				.display(display != null || refused ? display : rejection(result.getStatus()))
				.retryAfter(result.getRetryAfter())
				.build();
	}

	/**
	 * Tells whether a challenge was started on the request's connection. A login on another connection replaces the
	 * challenge, and an answer given to the older login must not let the newer one in.
	 */
	private static boolean isAskedOn(@NotNull PendingVerificationChallenge challenge, @NotNull VerificationResolutionRequest request) {
		return Objects.equals(challenge.getConnectionUniqueId(), request.getConnectionUniqueId());
	}

	/**
	 * Tells the player that too many codes were wrong, as the login ends.
	 */
	private @NotNull VerificationProcessDisplay limited(@NotNull Duration retryAfter) {
		return VerificationProcessDisplay.of(messages.login().tooManyWrongCodes(retryAfter.toSeconds()));
	}

	/**
	 * Asks again for a code the challenge did not take: a wrong code is invalid, and a code without a challenge to
	 * take it finds nothing pending.
	 */
	private @NotNull VerificationProcessDisplay rejection(@NotNull VerificationChallengeStatus status) {
		return VerificationProcessDisplay.asking(VerificationPrompts.CODE,
				status == VerificationChallengeStatus.INVALID ? messages.invalidCode() : messages.noPending());
	}

	private @NotNull VerificationResolutionResult handleResolutionUnavailable(
			@NotNull UUID uniqueId,
			@Nullable String providerId,
			@NotNull String methodId,
			@NotNull VerificationPolicyResolver.ResolvedProviderPolicy providerPolicy,
			@Nullable VerificationPolicyResolver.ResolvedMethodPolicy methodPolicy
	) {
		UnavailableSelectionPolicy unavailablePolicy = methodPolicy != null
				? methodPolicy.unavailableSelectionPolicy()
				: providerPolicy.unavailableSelectionPolicy();
		if (unavailablePolicy == null)
			unavailablePolicy = UnavailableSelectionPolicy.CLEAR_SELECTION;
		if (unavailablePolicy == UnavailableSelectionPolicy.CLEAR_SELECTION)
			persistenceService.deleteSelection(uniqueId, providerId);

		boolean required = methodPolicy != null ? methodPolicy.required() : providerPolicy.required();
		VerificationResolutionStatus status = required
				? VerificationResolutionStatus.DENIED
				: VerificationResolutionStatus.SKIPPED;
		return VerificationResolutionResult.of(status, null, methodId, required, false);
	}

	private @NotNull VerificationResolutionStatus toResolutionStatus(@NotNull VerificationChallengeStatus status) {
		if (status == VerificationChallengeStatus.VERIFIED) return VerificationResolutionStatus.SATISFIED;
		if (status == VerificationChallengeStatus.WAITING || status == VerificationChallengeStatus.INVALID)
			return VerificationResolutionStatus.WAITING;

		if (status == VerificationChallengeStatus.PROVIDER_UNSUPPORTED
				|| status == VerificationChallengeStatus.PROVIDER_VERIFICATION_DISABLED)
			return VerificationResolutionStatus.SKIPPED;

		return VerificationResolutionStatus.DENIED;
	}

	private boolean supportsVerification(@Nullable String providerId) {
		if (providerId == null || providerId.isBlank()) return false;

		return providerManager.getProviders().stream()
				.anyMatch(provider -> provider != null
						&& provider.getDescriptor() != null
						&& providerId.equalsIgnoreCase(provider.getDescriptor().getId())
						&& provider.getDescriptor().supportsFeature("verification"));
	}
}
