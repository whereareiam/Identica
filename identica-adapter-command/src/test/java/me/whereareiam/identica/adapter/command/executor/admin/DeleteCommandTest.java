package me.whereareiam.identica.adapter.command.executor.admin;

import me.whereareiam.identica.adapter.command.testing.TestCommandLinks;
import me.whereareiam.identica.adapter.command.text.AccountCommandMessages;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.model.config.Commands;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.AccountOperationRequest;
import me.whereareiam.identica.text.AccountMessages;
import me.whereareiam.identica.text.GeneratedAccountMessages;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Delete Command")
class DeleteCommandTest {
	private final CommandMessages commandMessages = new GeneratedCommandMessages();
	private final AccountCommandMessages.Delete messages = commandMessages.account().delete();
	private final AccountMessages accountMessages = new GeneratedAccountMessages();
	private final AccountService accounts = mock(AccountService.class);
	private final Commands commands = commands(Duration.ofMinutes(1));
	private final DeleteCommand command = new DeleteCommand(() -> commands, commandMessages, accountMessages, TestCommandLinks.create(), accounts);
	private final Account alice = Account.builder().uniqueId(UUID.randomUUID()).username("Alice").build();
	private final TestIdentity admin = new TestIdentity(UUID.randomUUID(), null, "Admin");

	@BeforeEach
	void registerAlice() {
		when(accounts.find("Alice")).thenReturn(List.of(alice));
		when(accounts.find(alice.getUniqueId())).thenReturn(Optional.of(alice));
	}

	@DisplayName("Asks for confirmation and deletes nothing yet")
	@Test
	void requestAsksForConfirmation() {
		command.delete(admin, "Alice");

		assertEquals(List.of(request(alice)), admin.getSent());
		verify(accounts, never()).delete(any());
	}

	@DisplayName("Confirming deletes the account and disconnects its player with the configured message")
	@Test
	void confirmDeletesAndDisconnects() {
		command.delete(admin, "Alice");
		command.confirmDelete(admin);

		ArgumentCaptor<AccountOperationRequest> request = ArgumentCaptor.forClass(AccountOperationRequest.class);
		verify(accounts).delete(request.capture());
		assertEquals(alice, request.getValue().getAccount());
		assertTrue(request.getValue().isDisconnect());
		assertEquals(accountMessages.deleted(), request.getValue().getDisconnectMessage());
		assertEquals("admin-delete", request.getValue().getReason());
		assertEquals(List.of(request(alice), messages.done(alice.getUniqueId().toString())), admin.getSent());
	}

	@DisplayName("A target given as a unique id resolves to that account")
	@Test
	void uniqueIdTargetResolvesTheAccount() {
		command.delete(admin, alice.getUniqueId().toString());
		command.confirmDelete(admin);

		ArgumentCaptor<AccountOperationRequest> request = ArgumentCaptor.forClass(AccountOperationRequest.class);
		verify(accounts).delete(request.capture());
		assertEquals(alice, request.getValue().getAccount());
	}

	@DisplayName("Cancelling keeps the account, and a later confirm finds nothing pending")
	@Test
	void cancelKeepsTheAccount() {
		command.delete(admin, "Alice");
		command.cancelDelete(admin);
		command.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		assertEquals(List.of(request(alice), messages.cancelled(), messages.noPending()), admin.getSent());
	}

	@DisplayName("Cancelling without a pending request says so")
	@Test
	void cancelWithoutRequest() {
		command.cancelDelete(admin);

		assertEquals(List.of(messages.noPending()), admin.getSent());
	}

	@DisplayName("Confirming without a pending request deletes nothing")
	@Test
	void confirmWithoutRequest() {
		command.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		assertEquals(List.of(messages.noPending()), admin.getSent());
	}

	@DisplayName("A confirmation after the window has passed deletes nothing and is used up")
	@Test
	void staleConfirmDeletesNothing() throws InterruptedException {
		commands.getBehavior().getClear().setConfirmTtl(Duration.ofMillis(1));
		command.delete(admin, "Alice");
		Thread.sleep(20);

		command.confirmDelete(admin);
		command.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		assertEquals(List.of(request(alice), messages.expired(), messages.noPending()), admin.getSent());
	}

	@DisplayName("Another administrator cannot confirm someone else's request")
	@Test
	void confirmationBelongsToItsSender() {
		TestIdentity other = new TestIdentity(UUID.randomUUID(), null, "Admin");
		command.delete(admin, "Alice");
		command.confirmDelete(other);

		verify(accounts, never()).delete(any());
		assertEquals(List.of(messages.noPending()), other.getSent());
	}

	@DisplayName("The latest request replaces an earlier one")
	@Test
	void latestRequestWins() {
		Account bob = Account.builder().uniqueId(UUID.randomUUID()).username("Bob").build();
		when(accounts.find("Bob")).thenReturn(List.of(bob));

		command.delete(admin, "Alice");
		command.delete(admin, "Bob");
		command.confirmDelete(admin);

		ArgumentCaptor<AccountOperationRequest> request = ArgumentCaptor.forClass(AccountOperationRequest.class);
		verify(accounts).delete(request.capture());
		assertEquals(bob, request.getValue().getAccount());
	}

	@DisplayName("An unknown target is reported and leaves nothing to confirm")
	@Test
	void unknownTarget() {
		when(accounts.find("Nobody")).thenReturn(List.of());

		command.delete(admin, "Nobody");
		command.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		assertEquals(List.of(commandMessages.accountNotFound("Nobody"), messages.noPending()), admin.getSent());
	}

	@DisplayName("An unknown unique id is reported and leaves nothing to confirm")
	@Test
	void unknownUniqueId() {
		UUID unknown = UUID.randomUUID();
		when(accounts.find(unknown)).thenReturn(Optional.empty());

		command.delete(admin, unknown.toString());

		assertEquals(List.of(commandMessages.accountNotFound(unknown.toString())), admin.getSent());
	}

	@DisplayName("A name shared by several accounts lists them and leaves nothing to confirm")
	@Test
	void ambiguousTargetListsTheMatches() {
		Account other = Account.builder().uniqueId(UUID.randomUUID()).username("Alice").build();
		when(accounts.find("Alice")).thenReturn(List.of(alice, other));

		command.delete(admin, "Alice");
		command.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		Message listing = commandMessages.matches().list(2, "Alice", CommandLinks.lines(List.of(picks(alice), picks(other))));
		assertEquals(List.of(listing, messages.noPending()), admin.getSent());
	}

	@DisplayName("A failing deletion is reported instead of the success message")
	@Test
	void failureIsReported() {
		doThrow(new IllegalStateException("storage")).when(accounts).delete(any());

		command.delete(admin, "Alice");
		command.confirmDelete(admin);

		assertEquals(List.of(request(alice), messages.failed("storage")), admin.getSent());
	}

	static Commands commands(Duration confirmTtl) {
		Commands.Behavior.Clear clear = new Commands.Behavior.Clear();
		clear.setConfirmTtl(confirmTtl);
		Commands.Behavior behavior = new Commands.Behavior();
		behavior.setClear(clear);
		Commands commands = new Commands();
		commands.setBehavior(behavior);
		return commands;
	}

	/** The question whether to delete an account, with the answers to click. */
	private Message request(Account account) {
		return messages.request(
				account.getUsername(),
				account.getUniqueId().toString(),
				Value.linked(Value.nested(messages.confirm()), Value.Link.runCommand("/admin-delete-confirm")),
				Value.linked(Value.nested(messages.cancel()), Value.Link.runCommand("/admin-delete-cancel"))
		);
	}

	/** An account of the list, which a click deletes instead. */
	private Value picks(Account account) {
		String uniqueId = account.getUniqueId().toString();

		return Value.linked(
				Value.nested(commandMessages.matches().account(uniqueId, account.getUsername())),
				Value.Link.runCommand("/admin-delete " + uniqueId)
		);
	}
}
