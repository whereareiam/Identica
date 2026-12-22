package me.whereareiam.identica.provider.credential.command;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.account.CredentialPasswords;
import me.whereareiam.identica.provider.credential.config.CredentialSettings;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.util.UniqueIdGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Password Change Command")
class PasswordChangeCommandTest {
	private static final UUID UNIQUE_ID = UUID.randomUUID();

	private final CredentialMessages messages = new GeneratedCredentialMessages();
	private final SessionService sessions = mock(SessionService.class);
	private final CredentialAccountService accounts = mock(CredentialAccountService.class);
	private final TestIdentity identity = new TestIdentity(UNIQUE_ID, UNIQUE_ID, "Player_credential");

	@DisplayName("Finds the password of a renamed player in another provider's session by the username of the login")
	@Test
	void findsThePasswordByTheUsernameOfTheLogin() {
		identity.setConnectionUsername("Player");
		when(sessions.findByConnection(any(), any())).thenReturn(CompletableFuture.completedFuture(Optional.of(
				Session.builder().uniqueId(UNIQUE_ID).providerId("premium").build()
		)));
		when(accounts.find(any())).thenReturn(Optional.empty());

		command().changePassword(identity, "current", "next", "next");

		verify(accounts).find(String.valueOf(UniqueIdGenerator.offlinePlayerUniqueId("Player")));
		assertEquals(List.of(messages.login().notRegistered()), identity.getSent());
	}

	private PasswordChangeCommand command() {
		return new PasswordChangeCommand(
				messages,
				CredentialSettings::new,
				sessions,
				accounts,
				mock(CryptographyService.class),
				mock(CredentialPasswords.class)
		);
	}
}
