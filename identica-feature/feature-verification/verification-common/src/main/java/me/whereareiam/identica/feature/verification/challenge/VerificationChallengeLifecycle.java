package me.whereareiam.identica.feature.verification.challenge;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.event.challenge.VerificationChallengeFailedEvent;
import me.whereareiam.identica.feature.verification.event.challenge.VerificationChallengeStartedEvent;
import me.whereareiam.identica.feature.verification.event.challenge.VerificationChallengeSucceededEvent;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeContext;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.process.VerificationChallengeProcess;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationChallengeLifecycle {
	private final VerificationPersistenceService persistenceService;
	private final VerificationChallengeStore challengeStore;
	private final VerificationStateCodec stateCodec;
	private final VerificationRegistry methodRegistry;
	private final Provider<VerificationSettings> verificationProvider;
	private final EventManager eventManager;

	public boolean hasActiveChallenge(@NotNull UUID uniqueId, @Nullable String providerId, @Nullable String purpose) {
		return challengeStore.findActive(uniqueId, providerId, purpose).isPresent();
	}

	public @NotNull VerificationChallengeResult<?> submitChallengeInteraction(
			@NotNull String challengeId,
			@NotNull VerificationInteraction interaction
	) {
		PendingVerificationChallenge record = challengeStore.find(challengeId).orElse(null);
		if (record == null)
			return VerificationChallengeResult.of(
					VerificationChallengeStatus.EXPIRED,
					challengeId,
					null,
				null,
				false
			);

		return submit(record, interaction);
	}

	public @NotNull VerificationChallengeResult<?> submitChallengeInteraction(
			@NotNull UUID uniqueId,
			@Nullable String providerId,
			@Nullable String purpose,
			@NotNull VerificationInteraction interaction
	) {
		PendingVerificationChallenge record = challengeStore.findActive(uniqueId, providerId, purpose).orElse(null);
		if (record == null)
			return VerificationChallengeResult.of(
						VerificationChallengeStatus.METHOD_NOT_SELECTED,
						null,
						null,
					providerId,
					false
			);

		return submit(record, interaction);
	}

	/**
	 * Starts a method's challenge for a request that has to be verified.
	 *
	 * @param request what has to be verified
	 * @param enrollments the account's enrollments of the method
	 * @param method the selected method
	 * @param required whether the policy requires the method
	 * @return the started challenge
	 */
	public @NotNull VerificationChallengeResult<?> startChallenge(
			@NotNull VerificationResolutionRequest request,
			@NotNull List<VerificationEnrollment> enrollments,
			@NotNull VerificationMethod method,
			boolean required
	) {
		return start(request, enrollments, method, method.challenge(), required);
	}

	/**
	 * Keeps the challenge only once the method has given it a state; a method without one asks nothing.
	 */
	private <S extends VerificationChallengeState> @NotNull VerificationChallengeResult<S> start(
			@NotNull VerificationResolutionRequest request,
			@NotNull List<VerificationEnrollment> enrollments,
			@NotNull VerificationMethod method,
			@NotNull VerificationChallengeProcess<S> process,
			boolean required
	) {
		long now = System.currentTimeMillis();
		VerificationChallengeContext<S> context = VerificationChallengeContext.<S>builder()
				.challengeId(UUID.randomUUID().toString())
				.subjectUniqueId(request.getUniqueId())
				.methodId(method.descriptor().getId())
				.enrollments(enrollments)
				.providerId(request.getProviderId())
				.purpose(request.getPurpose())
				.required(required)
				.connectionUniqueId(request.getConnectionUniqueId())
				.address(request.getAddress())
				.expiresAt(now + verificationProvider.get().challengeTtlMillis())
				.build();

		VerificationChallengeResult<S> result = process.start(context);
		if (result.getState() != null) challengeStore.put(pending(context, result, now));

		result.setChallengeId(context.getChallengeId());
		result.setMethodId(context.getMethodId());
		result.setProviderId(context.getProviderId());
		result.setRequired(required);
		eventManager.call(new VerificationChallengeStartedEvent(context.getSubjectUniqueId(), context.getProviderId(), context.getMethodId(), context.getChallengeId()));

		return result;
	}

	private <S extends VerificationChallengeState> @NotNull PendingVerificationChallenge pending(
			@NotNull VerificationChallengeContext<S> context,
			@NotNull VerificationChallengeResult<S> result,
			long createdAt
	) {
		return PendingVerificationChallenge.builder()
				.challengeId(context.getChallengeId())
				.uniqueId(context.getSubjectUniqueId())
				.methodId(context.getMethodId())
				.providerId(context.getProviderId())
				.purpose(context.getPurpose())
				.required(context.isRequired())
				.connectionUniqueId(context.getConnectionUniqueId())
				.address(context.getAddress())
				.display(result.getDisplay())
				.stateType(result.getState().getClass().getName())
				.statePayload(stateCodec.encode(result.getState()))
				.createdAt(createdAt)
				.expiresAt(context.getExpiresAt())
				.build();
	}

	private static <S extends VerificationChallengeState> @NotNull VerificationChallengeContext<S> context(
			@NotNull PendingVerificationChallenge record,
			@NotNull List<VerificationEnrollment> enrollments,
			@Nullable S state
	) {
		return VerificationChallengeContext.<S>builder()
				.challengeId(record.getChallengeId())
				.subjectUniqueId(record.getUniqueId())
				.methodId(record.getMethodId())
				.enrollments(enrollments)
				.providerId(record.getProviderId())
				.purpose(record.getPurpose())
				.required(record.isRequired())
				.connectionUniqueId(record.getConnectionUniqueId())
				.address(record.getAddress())
				.expiresAt(record.getExpiresAt())
				.state(state)
				.build();
	}

	private @NotNull VerificationChallengeResult<?> submit(
			@NotNull PendingVerificationChallenge record,
			@NotNull VerificationInteraction interaction
	) {
		VerificationMethod method = methodRegistry.find(record.getMethodId()).orElse(null);
		if (method == null)
			return VerificationChallengeResult.of(
						VerificationChallengeStatus.METHOD_UNAVAILABLE,
						record.getChallengeId(),
						record.getMethodId(),
					record.getProviderId(),
					record.isRequired()
			);

		VerificationChallengeResult<?> result = submitTyped(record, method.challenge(), interaction);
		if (result.getStatus() == VerificationChallengeStatus.VERIFIED) {
			challengeStore.markVerified(record);
			eventManager.call(new VerificationChallengeSucceededEvent(
					record.getUniqueId(),
					record.getProviderId(),
					record.getMethodId(),
					result.isRecoveryCodeUsed()
			));
			return result;
		}

		if (result.getStatus() == VerificationChallengeStatus.INVALID || result.getStatus() == VerificationChallengeStatus.DENIED)
			eventManager.call(new VerificationChallengeFailedEvent(
					record.getUniqueId(),
					record.getProviderId(),
					record.getMethodId(),
					result.getStatus()
			));

		if (result.getStatus() == VerificationChallengeStatus.DENIED) {
			challengeStore.clear(record);
			return result;
		}

		if (result.getState() != null) {
			VerificationChallengeState state = result.getState();
			record.setStateType(state.getClass().getName());
			record.setStatePayload(stateCodec.encode(state));
			challengeStore.put(record);
		}
		return result;
	}

	private <S extends VerificationChallengeState> @NotNull VerificationChallengeResult<S> submitTyped(
			@NotNull PendingVerificationChallenge record,
			@NotNull VerificationChallengeProcess<S> process,
			@NotNull VerificationInteraction interaction
	) {
		S state = stateCodec.decode(record.getStatePayload(), process.stateType());
		List<VerificationEnrollment> enrollments = persistenceService.findEnrollments(record.getUniqueId()).stream()
				.filter(enrollment -> enrollment != null && record.getMethodId().equalsIgnoreCase(enrollment.getMethodId()))
				.toList();

		if (state == null || enrollments.isEmpty())
			return VerificationChallengeResult.of(
						VerificationChallengeStatus.METHOD_UNAVAILABLE,
						record.getChallengeId(),
						record.getMethodId(),
					record.getProviderId(),
					record.isRequired()
			);

		return process.submit(context(record, enrollments, state), state, interaction);
	}
}
