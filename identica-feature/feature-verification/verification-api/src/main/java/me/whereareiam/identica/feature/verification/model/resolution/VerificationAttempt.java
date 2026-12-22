package me.whereareiam.identica.feature.verification.model.resolution;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.pipeline.state.StateKey;
import org.jetbrains.annotations.NotNull;

/**
 * What a player answered to the verification their pending journey waits for, such as a typed code or a confirmation
 * given outside the game. {@link me.whereareiam.identica.feature.verification.VerificationService#answerLogin} hands
 * it to the pipeline as input, and the provider's verification step passes it on with its
 * {@link VerificationResolutionRequest#getInteraction() resolution request}. It lives only in the run it starts and is
 * never saved with the pipeline state.
 */
@Getter
@RequiredArgsConstructor
public class VerificationAttempt {
	/**
	 * Key of the attempt in a pipeline state. Only lives during one run and is never saved.
	 */
	public static final StateKey<VerificationAttempt> KEY = StateKey.run("verification:attempt", VerificationAttempt.class);

	private final @NotNull VerificationInteraction interaction;
}
