package me.whereareiam.identica.provider.credential.account;

import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.cryptography.PasswordCandidate;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.type.PasswordChangeReason;
import me.whereareiam.identica.provider.credential.util.PasswordRules;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Credential Passwords")
class CredentialPasswordsTest {
	private static final String SUBJECT = "alice";

	private final CredentialAccountService accounts = mock(CredentialAccountService.class);
	private final CryptographyService cryptography = mock(CryptographyService.class);
	private final PasswordRules rules = mock(PasswordRules.class);
	private final CredentialAccount account = mock(CredentialAccount.class);
	private final CredentialPasswords passwords = new CredentialPasswords(accounts, cryptography, rules);

	@BeforeEach
	void registeredPlayer() {
		PasswordCandidate candidate = mock(PasswordCandidate.class);
		when(candidate.getPasswordHash()).thenReturn("hash");
		when(candidate.getHashingMethod()).thenReturn("method");
		when(cryptography.hash("Secret-123")).thenReturn(candidate);
		when(accounts.find(SUBJECT)).thenReturn(Optional.of(account));
	}

	@Test
	@DisplayName("Stores the hash of a reset password as a reset")
	void resets() {
		when(accounts.updatePassword(account, "hash", "method", PasswordChangeReason.RESET)).thenReturn(true);

		assertTrue(passwords.exists(SUBJECT));
		assertEquals(PasswordResetResult.Status.CHANGED, passwords.reset(SUBJECT, "Secret-123").getStatus());
	}

	@Test
	@DisplayName("Refuses a password that breaks a rule, naming the rule, and stores nothing")
	void refusesAWeakPassword() {
		Message broken = mock(Message.class);
		when(rules.check("Secret-123")).thenReturn(broken);

		PasswordResetResult result = passwords.reset(SUBJECT, "Secret-123");

		assertEquals(PasswordResetResult.Status.REFUSED, result.getStatus());
		assertSame(broken, result.getMessage());
		verify(accounts, never()).updatePassword(any(), any(), any(), any());
	}

	@Test
	@DisplayName("Reports a password that could not be stored")
	void reportsAFailure() {
		assertEquals(PasswordResetResult.Status.FAILED, passwords.reset(SUBJECT, "Secret-123").getStatus());
	}

	@Test
	@DisplayName("Has no password for a player who never registered one")
	void knowsWhoHasNone() {
		assertFalse(passwords.exists("bob"));
		assertEquals(PasswordResetResult.Status.NO_PASSWORD, passwords.reset("bob", "Secret-123").getStatus());
	}
}
