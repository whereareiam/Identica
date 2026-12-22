package me.whereareiam.identica.provider.credential.account;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.cryptography.PasswordCandidate;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.type.PasswordChangeReason;
import me.whereareiam.identica.provider.credential.util.PasswordRules;
import me.whereareiam.identica.provider.password.ProviderPasswords;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

/**
 * Replaces Credential passwords: checks the password rules, hashes the new password and stores it. The commands that
 * change a password and Identica's own resets all go through it.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class CredentialPasswords implements ProviderPasswords {
	private final CredentialAccountService credentialService;
	private final CryptographyService cryptographyService;
	private final PasswordRules passwordRules;

	@Override
	public boolean exists(@NotNull String providerSubject) {
		return credentialService.find(providerSubject).isPresent();
	}

	@Override
	public @NotNull PasswordResetResult reset(@NotNull String providerSubject, @NotNull String password) {
		return credentialService.find(providerSubject)
				.map(credential -> replace(credential, password, PasswordChangeReason.RESET))
				.orElseGet(PasswordResetResult::noPassword);
	}

	/**
	 * Replaces a player's password.
	 *
	 * @param credential the player's credential
	 * @param password the new password
	 * @param reason why it changes, kept in the password history
	 * @return the outcome
	 */
	public @NotNull PasswordResetResult replace(
			@NotNull CredentialAccount credential,
			@NotNull String password,
			@NotNull PasswordChangeReason reason
	) {
		Message violation = passwordRules.check(password);
		if (violation != null) return PasswordResetResult.refused(violation);

		PasswordCandidate candidate = cryptographyService.hash(password);
		if (candidate == null) return PasswordResetResult.failed();

		boolean stored = credentialService.updatePassword(credential, candidate.getPasswordHash(), candidate.getHashingMethod(), reason);

		return stored ? PasswordResetResult.changed() : PasswordResetResult.failed();
	}
}
