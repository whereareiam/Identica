package me.whereareiam.identica.addon.social.verification.setup;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelection;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Whether an account's logins are confirmed on the platform it is linked to.
 */
@RequiredArgsConstructor
public final class ConfirmationState {
	private final @NotNull VerificationService verification;

	/**
	 * Tells whether logins of an account are confirmed there, whichever way it logs in.
	 *
	 * @param account the account
	 * @return whether confirming is on
	 */
	public boolean isOn(@NotNull UUID account) {
		return verification.findSelections(account).stream()
				.map(VerificationSelection::getMethodId)
				.anyMatch(LinkedMethod.ID::equalsIgnoreCase);
	}

	/** Turns confirming off, whichever way the account logs in, and makes its recovery codes worthless. */
	public void turnOff(@NotNull UUID account) {
		verification.disableMethod(account, LinkedMethod.ID);
	}
}
