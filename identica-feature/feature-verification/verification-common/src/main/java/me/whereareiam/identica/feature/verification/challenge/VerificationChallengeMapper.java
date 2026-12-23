package me.whereareiam.identica.feature.verification.challenge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeContext;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;

/**
 * Turns the kept form of a challenge into what a method works with and what its caller is told, and back.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class VerificationChallengeMapper {
	static <S extends VerificationChallengeState> @NotNull PendingVerificationChallenge pending(
			@NotNull VerificationChallengeContext<S> context,
			@NotNull VerificationChallengeResult<S> result,
			@NotNull String statePayload,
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
				.statePayload(statePayload)
				.createdAt(createdAt)
				.expiresAt(context.getExpiresAt())
				.build();
	}

	static <S extends VerificationChallengeState> @NotNull VerificationChallengeContext<S> context(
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

	static <S extends VerificationChallengeState> @NotNull VerificationChallengeResult<S> unavailable(@NotNull PendingVerificationChallenge record) {
		return VerificationChallengeResult.of(
				VerificationChallengeStatus.METHOD_UNAVAILABLE,
				record.getChallengeId(),
				record.getMethodId(),
				record.getProviderId(),
				record.isRequired()
		);
	}

	static @NotNull VerificationChallengeResult<?> limited(@NotNull PendingVerificationChallenge record, @NotNull Duration retryAfter) {
		VerificationChallengeResult<?> result = VerificationChallengeResult.limited(retryAfter);
		result.setChallengeId(record.getChallengeId());
		result.setMethodId(record.getMethodId());
		result.setProviderId(record.getProviderId());
		result.setRequired(record.isRequired());

		return result;
	}
}
