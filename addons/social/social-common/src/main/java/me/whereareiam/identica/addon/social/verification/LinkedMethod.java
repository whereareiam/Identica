package me.whereareiam.identica.addon.social.verification;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.verification.login.LoginChallenge;
import me.whereareiam.identica.addon.social.verification.setup.LinkedEnrollment;
import me.whereareiam.identica.feature.verification.VerificationMethod;
import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import me.whereareiam.identica.feature.verification.process.VerificationChallengeProcess;
import me.whereareiam.identica.feature.verification.process.VerificationEnrollmentProcess;
import me.whereareiam.identica.feature.verification.type.VerificationMethodCapability;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Confirming logins on the platform an account is linked to, as one of Identica's verification methods. It is one method
 * for all platforms and stays registered whatever the settings say: Identica forgets a player's choice of a method that
 * is gone, which would let anyone in.
 */
@RequiredArgsConstructor
public final class LinkedMethod implements VerificationMethod {
	/** The method's id in Identica's settings and commands. */
	public static final String ID = "social";

	private final @NotNull LinkedEnrollment enrollment;
	private final @NotNull LoginChallenge challenge;

	@Override
	public @NotNull VerificationMethodDescriptor descriptor() {
		return VerificationMethodDescriptor.builder()
				.id(ID)
				.displayName("Linked account")
				.userEnrollable(true)
				.capabilities(Set.of(
						VerificationMethodCapability.USER_ENROLLABLE,
						VerificationMethodCapability.CHALLENGE,
						VerificationMethodCapability.RECOVERY_CODES,
						VerificationMethodCapability.OUT_OF_BAND
				))
				.build();
	}

	@Override
	public @NotNull VerificationEnrollmentProcess<?> enrollment() {
		return enrollment;
	}

	@Override
	public @NotNull VerificationChallengeProcess<?> challenge() {
		return challenge;
	}
}
