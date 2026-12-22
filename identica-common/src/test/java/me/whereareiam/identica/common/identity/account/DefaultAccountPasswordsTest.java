package me.whereareiam.identica.common.identity.account;

import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.model.provider.ProviderDescriptor;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.provider.password.ProviderPasswords;
import me.whereareiam.identica.type.provider.ProviderState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Default Account Passwords")
class DefaultAccountPasswordsTest {
	private static final UUID ALICE = UUID.randomUUID();

	private final ProviderManager providers = mock(ProviderManager.class);
	private final ProviderLinkPersistenceService links = mock(ProviderLinkPersistenceService.class);
	private final ProviderPasswords stored = mock(ProviderPasswords.class);
	private final DefaultAccountPasswords passwords = new DefaultAccountPasswords(providers, links);

	@BeforeEach
	void linkedAccount() {
		AccountProviderLink premium = link("premium", "uuid");
		AccountProviderLink credential = link("credential", "alice");
		when(links.findByUniqueId(ALICE)).thenReturn(List.of(premium, credential));
		when(stored.exists("alice")).thenReturn(true);
		when(stored.reset("alice", "Secret-123")).thenReturn(PasswordResetResult.changed());
	}

	@Test
	@DisplayName("Replaces the password at the linked provider that has one")
	void findsTheProviderWithThePassword() {
		when(providers.getProviders()).thenReturn(List.of(
				provider("premium", ProviderState.ENABLED, Set.of()),
				provider("credential", ProviderState.ENABLED, Set.of(stored))
		));

		assertTrue(passwords.exists(ALICE));
		assertEquals(PasswordResetResult.Status.CHANGED, passwords.reset(ALICE, "Secret-123").getStatus());
	}

	@Test
	@DisplayName("Finds no password at a provider that is turned off, or for an account without links")
	void leavesOutDisabledProviders() {
		when(providers.getProviders()).thenReturn(List.of(provider("credential", ProviderState.DISABLED, Set.of(stored))));

		assertFalse(passwords.exists(ALICE));
		assertEquals(PasswordResetResult.Status.NO_PASSWORD, passwords.reset(ALICE, "Secret-123").getStatus());
		assertFalse(passwords.exists(UUID.randomUUID()));
		verify(stored, never()).reset(any(), any());
	}

	private static AccountProviderLink link(String providerId, String subject) {
		AccountProviderLink link = mock(AccountProviderLink.class);
		when(link.getProviderId()).thenReturn(providerId);
		when(link.getProviderSubject()).thenReturn(subject);

		return link;
	}

	private static InternalProvider provider(String id, ProviderState state, Set<ProviderPasswords> passwords) {
		ProviderDescriptor descriptor = new ProviderDescriptor();
		descriptor.setId(id);

		return InternalProvider.builder().descriptor(descriptor).state(state).passwords(passwords).build();
	}
}
