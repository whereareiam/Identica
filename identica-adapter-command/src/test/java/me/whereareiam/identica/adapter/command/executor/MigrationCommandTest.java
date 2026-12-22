package me.whereareiam.identica.adapter.command.executor;

import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.adapter.command.text.MigrationCommandMessages;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.migration.operation.MigrationResult;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.model.provider.ProviderDescriptor;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderProfilePersistenceService;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.type.migration.MigrationResultStatus;
import me.whereareiam.identica.type.provider.ProviderState;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Migration Command")
class MigrationCommandTest {
	private final CommandMessages commandMessages = new GeneratedCommandMessages();
	private final MigrationCommandMessages messages = commandMessages.migration();
	private final TestIdentity sender = new TestIdentity(UUID.randomUUID(), null, "Admin");

	@Mock
	private AccountPersistenceService accountPersistenceService;
	@Mock
	private ProviderLinkPersistenceService providerLinkPersistenceService;
	@Mock
	private ProviderProfilePersistenceService providerProfilePersistenceService;
	@Mock
	private ProviderManager providerManager;
	@Mock
	private MigrationService migrationService;
	@Mock
	private IdentityService identityService;

	@Test
	@DisplayName("Shows provider unsupported when the service rejects the target")
	void startShowsProviderUnsupported() {
		Account target = account();
		when(accountPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(Optional.of(target));
		when(migrationService.start(any())).thenReturn(MigrationResult.builder()
				.status(MigrationResultStatus.TARGET_UNSUPPORTED)
				.build());

		command().start(sender, target.getUniqueId().toString(), "premium");

		assertEquals(List.of(messages.providerUnsupported("premium")), sender.getSent());
	}

	@Test
	@DisplayName("Shows provider unavailable when the service rejects an inactive target")
	void startShowsProviderUnavailable() {
		Account target = account();
		when(accountPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(Optional.of(target));
		when(migrationService.start(any())).thenReturn(MigrationResult.builder()
				.status(MigrationResultStatus.PROVIDER_UNAVAILABLE)
				.build());

		command().start(sender, target.getUniqueId().toString(), "premium");

		assertEquals(List.of(messages.providerUnavailable("premium")), sender.getSent());
	}

	@Test
	@DisplayName("Makes another linked provider primary")
	void primarySetsTheLinkExclusively() {
		Account target = linkedAccount();

		command().primary(sender, target.getUniqueId().toString(), "credential");

		verify(providerLinkPersistenceService).setPrimaryExclusive(target.getUniqueId(), "credential");
		assertEquals(List.of(messages.primarySet("credential", "PlayerOne")), sender.getSent());
	}

	@Test
	@DisplayName("Leaves an already primary provider as it is")
	void primaryLeavesTheCurrentPrimary() {
		Account target = linkedAccount();

		command().primary(sender, target.getUniqueId().toString(), "PREMIUM");

		verify(providerLinkPersistenceService, never()).setPrimaryExclusive(any(), any());
		assertEquals(List.of(messages.alreadyPrimary("PREMIUM", "PlayerOne")), sender.getSent());
	}

	@Test
	@DisplayName("Drops a linked provider that is not primary together with its profile")
	void dropRemovesTheLinkAndProfile() {
		Account target = linkedAccount();

		command().drop(sender, target.getUniqueId().toString(), "credential");

		verify(providerLinkPersistenceService).delete(target.getUniqueId(), "credential");
		verify(providerProfilePersistenceService).delete("credential", "alice");
		assertEquals(List.of(messages.dropped("credential", "PlayerOne")), sender.getSent());
	}

	@Test
	@DisplayName("Refuses to drop the primary provider")
	void dropRefusesThePrimary() {
		Account target = linkedAccount();

		command().drop(sender, target.getUniqueId().toString(), "premium");

		verify(providerLinkPersistenceService, never()).delete(any(), any());
		verify(providerProfilePersistenceService, never()).delete(any(), any());
		assertEquals(List.of(messages.primaryDropDenied()), sender.getSent());
	}

	@Test
	@DisplayName("Reports a provider the account is not linked to")
	void dropReportsAMissingLink() {
		Account target = linkedAccount();

		command().drop(sender, target.getUniqueId().toString(), "example");

		verify(providerLinkPersistenceService, never()).delete(any(), any());
		assertEquals(List.of(messages.notLinked("example", "PlayerOne")), sender.getSent());
	}

	@Test
	@DisplayName("Reports an account without provider links")
	void dropReportsNoLinks() {
		Account target = account();
		when(accountPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(Optional.of(target));
		when(providerLinkPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(List.of());

		command().drop(sender, target.getUniqueId().toString(), "credential");

		assertEquals(List.of(messages.noLinks("PlayerOne")), sender.getSent());
	}

	@Test
	@DisplayName("Lists the links by the names of their providers, marks the primary one and shows an unloaded provider by its id")
	void listsTheLinks() {
		Account target = linkedAccount();
		ProviderDescriptor premium = new ProviderDescriptor();
		premium.setId("premium");
		premium.setName("Premium");
		when(providerManager.getProviders()).thenReturn(List.of(InternalProvider.builder().descriptor(premium).state(ProviderState.ENABLED).build()));

		command().list(sender, target.getUniqueId().toString());

		assertEquals(List.of(messages.list("PlayerOne", CommandLinks.lines(List.of(
				Value.nested(messages.primaryLink("Premium", "premium")),
				Value.nested(messages.unloadedLink("credential"))
		)))), sender.getSent());
	}

	@Test
	@DisplayName("Reports a target no account answers to")
	void reportsAnUnknownTarget() {
		when(identityService.find("Nobody")).thenReturn(Optional.empty());
		when(accountPersistenceService.findByUsername("Nobody")).thenReturn(List.of());

		command().list(sender, "Nobody");

		assertEquals(List.of(commandMessages.accountNotFound("Nobody")), sender.getSent());
	}

	/**
	 * An account linked to Premium, its primary provider, and to Credential.
	 */
	private Account linkedAccount() {
		Account target = account();
		when(accountPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(Optional.of(target));
		when(providerLinkPersistenceService.findByUniqueId(target.getUniqueId())).thenReturn(List.of(
				link(target, "premium", true),
				link(target, "credential", false)
		));
		return target;
	}

	private static AccountProviderLink link(Account account, String providerId, boolean primary) {
		return AccountProviderLink.builder()
				.uniqueId(account.getUniqueId())
				.providerId(providerId)
				.providerSubject("alice")
				.primaryLink(primary)
				.build();
	}

	private MigrationCommand command() {
		return new MigrationCommand(
				commandMessages,
				accountPersistenceService,
				providerLinkPersistenceService,
				providerProfilePersistenceService,
				providerManager,
				migrationService,
				identityService
		);
	}

	private Account account() {
		return Account.builder()
				.uniqueId(UUID.randomUUID())
				.username("PlayerOne")
				.build();
	}
}
