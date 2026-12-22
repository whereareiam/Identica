package me.whereareiam.identica.feature.verification;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Recovery codes: single-use codes that stand in for a verification method the player cannot use, such as a lost
 * authenticator app. Every method with {@link me.whereareiam.identica.feature.verification.type.VerificationMethodCapability#RECOVERY_CODES}
 * offers them the same way: its enrollment returns generated codes with
 * {@link me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult#getRecoveryCodes()},
 * which Identica shows once and stores hashed when the enrollment is activated, and its challenge redeems them.
 */
public interface VerificationRecoveryCodes {
	/**
	 * Generates codes for a new enrollment, as many and as long as the verification settings say.
	 *
	 * @return the codes in the form the player is shown, or an empty list when recovery codes are turned off
	 */
	@NotNull List<String> generate();

	/**
	 * Uses up one of an account's stored codes. Of several proxies offering the same code at once, exactly one
	 * succeeds.
	 *
	 * @param uniqueId account the code belongs to
	 * @param methodId method the code stands in for
	 * @param code the code as the player typed it; case and separators do not matter
	 * @return whether the code was valid and is now used
	 */
	boolean redeem(@NotNull UUID uniqueId, @NotNull String methodId, @NotNull String code);
}
