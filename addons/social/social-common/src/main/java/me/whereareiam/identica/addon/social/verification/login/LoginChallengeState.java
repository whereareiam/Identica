package me.whereareiam.identica.addon.social.verification.login;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import org.jetbrains.annotations.Nullable;

/**
 * What Identica keeps of a login that waits for the member.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LoginChallengeState implements VerificationChallengeState {
	/** The question the member was asked, or {@code null} when nobody could be asked and only a recovery code helps. */
	private @Nullable String question;
	/** The id of the platform they were asked on, or {@code null} like the question. */
	private @Nullable String platform;
}
