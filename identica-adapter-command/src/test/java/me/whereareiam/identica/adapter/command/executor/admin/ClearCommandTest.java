package me.whereareiam.identica.adapter.command.executor.admin;

import me.whereareiam.identica.adapter.command.testing.TestCommandLinks;
import me.whereareiam.identica.adapter.command.text.AccountCommandMessages;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Clear Command")
class ClearCommandTest {
	private final CommandMessages commandMessages = new GeneratedCommandMessages();
	private final AccountCommandMessages.Clear messages = commandMessages.account().clear();
	private final AccountMessages accountMessages = new GeneratedAccountMessages();
	private final AccountService accounts = mock(AccountService.class);
	private final Commands commands = DeleteCommandTest.commands(Duration.ofMinutes(1));
	private final ClearCommand command = new ClearCommand(() -> commands, commandMessages, accountMessages, TestCommandLinks.create(), accounts);
	private final Account alice = Account.builder().uniqueId(UUID.randomUUID()).username("Alice").build();
	private final TestIdentity admin = new TestIdentity(UUID.randomUUID(), null, "Admin");

	@BeforeEach
	void registerAlice() {
		when(accounts.find("Alice")).thenReturn(List.of(alice));
	}

	@DisplayName("Confirming clears the account, not deletes it, and disconnects its player")
	@Test
	void confirmClearsAndDisconnects() {
		command.clear(admin, "Alice");
		verify(accounts, never()).clear(any());

		command.confirmClear(admin);

		ArgumentCaptor<AccountOperationRequest> request = ArgumentCaptor.forClass(AccountOperationRequest.class);
		verify(accounts).clear(request.capture());
		verify(accounts, never()).delete(any());
		assertEquals(alice, request.getValue().getAccount());
		assertTrue(request.getValue().isDisconnect());
		assertEquals(accountMessages.cleared(), request.getValue().getDisconnectMessage());
		assertEquals("admin-clear", request.getValue().getReason());
		assertEquals(List.of(request(alice), messages.done(alice.getUniqueId().toString())), admin.getSent());
	}

	@DisplayName("Cancelling keeps the account")
	@Test
	void cancelKeepsTheAccount() {
		command.clear(admin, "Alice");
		command.cancelClear(admin);
		command.confirmClear(admin);

		verify(accounts, never()).clear(any());
		assertEquals(List.of(request(alice), messages.cancelled(), messages.noPending()), admin.getSent());
	}

	@DisplayName("A confirmation after the window has passed clears nothing")
	@Test
	void staleConfirmClearsNothing() throws InterruptedException {
		commands.getBehavior().getClear().setConfirmTtl(Duration.ofMillis(1));
		command.clear(admin, "Alice");
		Thread.sleep(20);

		command.confirmClear(admin);

		verify(accounts, never()).clear(any());
		assertEquals(List.of(request(alice), messages.expired()), admin.getSent());
	}

	@DisplayName("A pending clear and a pending delete of one administrator stay apart")
	@Test
	void clearAndDeleteKeepTheirOwnRequests() {
		DeleteCommand delete = new DeleteCommand(() -> commands, commandMessages, accountMessages, TestCommandLinks.create(), accounts);
		command.clear(admin, "Alice");

		delete.confirmDelete(admin);

		verify(accounts, never()).delete(any());
		verify(accounts, never()).clear(any());
	}

	/** The question whether to clear an account, with the answers to click. */
	private Message request(Account account) {
		return messages.request(
				account.getUsername(),
				account.getUniqueId().toString(),
				Value.linked(Value.nested(messages.confirm()), Value.Link.runCommand("/admin-clear-confirm")),
				Value.linked(Value.nested(messages.cancel()), Value.Link.runCommand("/admin-clear-cancel"))
		);
	}
}
