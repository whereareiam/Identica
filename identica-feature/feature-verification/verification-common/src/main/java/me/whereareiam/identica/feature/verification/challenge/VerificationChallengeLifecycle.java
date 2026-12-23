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
import me.whereareiam.identica.model.attempt.Attempt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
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
	private final WrongCodeLimit wrongCodes;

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
	 * Starts a method's challenge for a request that has to be verified, unless too many wrong codes were entered.
	 *
	 * @param request what has to be verified
	 * @param enrollments the account's enrollments of the method
	 * @param method the selected method
	 * @param required whether the policy requires the method
	 * @return the started challenge, or a {@link VerificationChallengeStatus#LIMITED limited} one
	 */
	public @NotNull VerificationChallengeResult<?> startChallenge(
			@NotNull VerificationResolutionRequest request,
			@NotNull List<VerificationEnrollment> enrollments,
			@NotNull VerificationMethod method,
			boolean required
	) {
		Duration retryAfter = wrongCodes.retryAfter(request);
		if (!retryAfter.isZero()) {
			VerificationChallengeResult<?> limited = VerificationChallengeResult.limited(retryAfter);
			limited.setMethodId(method.descriptor().getId());
			limited.setProviderId(request.getProviderId());
			limited.setRequired(required);

			return limited;
		}

		return start(request, enrollments, method, method.challenge(), required);
	}

	/**
	 * Tells whether a waiting challenge takes no answer for now, because too many were wrong.
	 */
	public boolean isLimited(@NotNull PendingVerificationChallenge record) {
		return !wrongCodes.retryAfter(record).isZero();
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
		if (result.getState() != null) challengeStore.put(VerificationChallengeMapper.pending(context, result, stateCodec.encode(result.getState()), now));

		result.setChallengeId(context.getChallengeId());
		result.setMethodId(context.getMethodId());
		result.setProviderId(context.getProviderId());
		result.setRequired(required);
		eventManager.call(new VerificationChallengeStartedEvent(context.getSubjectUniqueId(), context.getProviderId(), context.getMethodId(), context.getChallengeId()));

		return result;
	}

	private @NotNull VerificationChallengeResult<?> submit(
			@NotNull PendingVerificationChallenge record,
			@NotNull VerificationInteraction interaction
	) {
		VerificationMethod method = methodRegistry.find(record.getMethodId()).orElse(null);
		if (method == null)
			return VerificationChallengeMapper.unavailable(record);

		Attempt attempt = wrongCodes.take(record);
		if (!attempt.isAllowed()) return limited(record, attempt.getRetryAfter());

		VerificationChallengeResult<?> result = submitTyped(record, method.challenge(), interaction);
		if (result.getStatus() != VerificationChallengeStatus.INVALID) wrongCodes.giveBack(attempt);
		if (result.getStatus() == VerificationChallengeStatus.VERIFIED) {
			wrongCodes.clear(record);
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

		Duration retryAfter = result.getStatus() == VerificationChallengeStatus.INVALID ? wrongCodes.retryAfter(record) : Duration.ZERO;
		if (!retryAfter.isZero()) return limited(record, retryAfter);

		if (result.getState() != null) {
			VerificationChallengeState state = result.getState();
			record.setStateType(state.getClass().getName());
			record.setStatePayload(stateCodec.encode(state));
			challengeStore.put(record);
		}
		return result;
	}

	/**
	 * Takes no answer for now. A login ends with it, while the challenge of an action waits until it expires.
	 */
	private @NotNull VerificationChallengeResult<?> limited(@NotNull PendingVerificationChallenge record, @NotNull Duration retryAfter) {
		if (LoginVerification.isLogin(record.getPurpose())) challengeStore.clear(record);

		return VerificationChallengeMapper.limited(record, retryAfter);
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
			return VerificationChallengeMapper.unavailable(record);

		return process.submit(VerificationChallengeMapper.context(record, enrollments, state), state, interaction);
	}
}
