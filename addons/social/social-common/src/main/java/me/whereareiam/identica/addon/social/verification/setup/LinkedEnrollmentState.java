package me.whereareiam.identica.addon.social.verification.setup;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.feature.verification.state.VerificationEnrollmentState;

import java.util.List;

/**
 * Confirming logins that is being turned on: the player was shown these recovery codes and has to say that
 * they kept them.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LinkedEnrollmentState implements VerificationEnrollmentState {
	/** What players read for the platform. */
	private String platform;
	private List<String> recoveryCodes;

	@Override
	public String label() {
		return platform;
	}
}
