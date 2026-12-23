package me.whereareiam.identica.feature.verification.model.resolution;

import lombok.*;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;

/**
 * Result returned when resolving the provider verification requirement.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class VerificationResolutionResult {
	private VerificationResolutionStatus status;
	private String challengeId;
	private String methodId;
	private boolean required;
	private boolean recoveryCodeUsed;
	/**
	 * What to show the player: the words of the method whose challenge waits, refused or did not accept the answer.
	 * Always set for {@link VerificationResolutionStatus#REJECTED REJECTED}. Otherwise {@code null} when the method has
	 * none, and the provider speaks in its own words.
	 */
	private @Nullable VerificationProcessDisplay display;
	/**
	 * Why the active challenge did not accept the interaction of the request, set when the status is
	 * {@link VerificationResolutionStatus#REJECTED REJECTED}: {@link VerificationChallengeStatus#INVALID INVALID} for a
	 * wrong code, another status when there was no challenge to take the interaction.
	 */
	private @Nullable VerificationChallengeStatus rejection;
	/**
	 * How long until another answer is taken, set when the status is
	 * {@link VerificationResolutionStatus#DENIED DENIED} because too many were wrong, and {@code null} otherwise.
	 */
	private @Nullable Duration retryAfter;

	/**
	 * Creates a resolution result.
	 *
	 * @param status resolution status
	 * @param challengeId challenge id
	 * @param methodId method id
	 * @param required whether verification is required
	 * @param recoveryCodeUsed whether a recovery code was used
	 * @return resolution result
	 */
	public static VerificationResolutionResult of(
			VerificationResolutionStatus status,
			@Nullable String challengeId,
			@Nullable String methodId,
			boolean required,
			boolean recoveryCodeUsed
	) {
		return VerificationResolutionResult.builder()
				.status(status)
				.challengeId(challengeId)
				.methodId(methodId)
				.required(required)
				.recoveryCodeUsed(recoveryCodeUsed)
				.build();
	}
}
