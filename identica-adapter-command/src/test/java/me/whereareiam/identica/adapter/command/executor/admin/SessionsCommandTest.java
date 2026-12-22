package me.whereareiam.identica.adapter.command.executor.admin;

import me.whereareiam.commandant.Pagination;
import me.whereareiam.identica.adapter.command.testing.TestCommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.common.config.defaults.CommandsDefaults;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionCloseRequest;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.model.config.Commands;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Sessions Command")
class SessionsCommandTest {
	private final CommandMessages messages = new GeneratedCommandMessages();
	private final SessionMessages sessionMessages = new GeneratedSessionMessages();
	private final Commands commands = new CommandsDefaults().supply(new Commands());
	private final SessionService sessions = mock(SessionService.class);
	private final TestIdentity admin = new TestIdentity(UUID.randomUUID(), null, "Admin");
	private final UUID uniqueId = UUID.randomUUID();
	private final SessionsCommand command = new SessionsCommand(
			messages,
			sessionMessages,
			TestCommandLinks.create(),
			() -> commands,
			mock(AccountPersistenceService.class),
			sessions,
			mock(IdentityService.class)
	);

	@BeforeEach
	void openSession() {
		commands.getBehavior().getSessions().setListPageSize(2);
		Session session = Session.builder()
				.uniqueId(uniqueId)
				.providerId("credential")
				.originalUsername("Alice")
				.connection(new SessionConnection("proxy-a", UUID.randomUUID()))
				.build();
		when(sessions.findBySessionId("alice")).thenReturn(CompletableFuture.completedFuture(Optional.of(session)));
		when(sessions.findByUniqueId(uniqueId)).thenReturn(CompletableFuture.completedFuture(Optional.of(session)));
		when(sessions.close(any(SessionCloseRequest.class))).thenReturn(CompletableFuture.completedFuture(null));
	}

	@DisplayName("Ending a session asks for the player to be disconnected and tells them why")
	@Test
	void endAsksForDisconnect() {
		command.end(admin, uniqueId.toString());

		ArgumentCaptor<SessionCloseRequest> request = ArgumentCaptor.forClass(SessionCloseRequest.class);
		verify(sessions).close(request.capture());
		assertTrue(request.getValue().isDisconnect());
		assertEquals(sessionMessages.ended(), request.getValue().getDisconnectMessage());
		assertEquals(List.of(messages.session().ended(Value.text("Alice"), uniqueId.toString())), admin.getSent());
	}

	@DisplayName("Ending a session that does not exist says so")
	@Test
	void endReportsAMissingSession() {
		UUID unknown = UUID.randomUUID();
		when(sessions.findByUniqueId(unknown)).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

		command.end(admin, unknown.toString());

		assertEquals(List.of(messages.session().notFound(unknown.toString())), admin.getSent());
	}

	@DisplayName("Lists a page of the configured size with sessions that open on a click, and the page line below")
	@Test
	void listsAPageOfTheConfiguredSize() {
		when(sessions.list(2, 2)).thenReturn(page(2, 5));

		command.list(admin, 2);

		assertEquals(List.of(listing(), pageLine(5, 2)), admin.getSent());
	}

	@DisplayName("Shows the last page when a later one is asked for")
	@Test
	void showsTheLastPageInsteadOfALaterOne() {
		when(sessions.list(9, 2)).thenReturn(CompletableFuture.completedFuture(new SessionService.Page(List.of(), 9, 2, 3)));
		when(sessions.list(2, 2)).thenReturn(page(2, 3));

		command.list(admin, 9);

		assertEquals(List.of(listing(), pageLine(3, 2)), admin.getSent());
	}

	@DisplayName("Shows the page line of a single page only when the configuration asks for it")
	@Test
	void showsTheLineOfASinglePageOnRequest() {
		when(sessions.list(1, 2)).thenReturn(page(1, 1));

		command.list(admin, 1);
		assertEquals(List.of(listing()), admin.getSent());

		commands.getBehavior().getPagination().setShowIfOnePage(true);
		command.list(admin, 1);
		assertEquals(3, admin.getSent().size());
	}

	@DisplayName("Says that there are no sessions instead of an empty list")
	@Test
	void reportsNoSessions() {
		when(sessions.list(anyInt(), anyInt()))
				.thenReturn(CompletableFuture.completedFuture(new SessionService.Page(List.of(), 1, 2, 0)));

		command.sessions(admin, 1);

		assertEquals(List.of(messages.session().empty()), admin.getSent());
	}

	private static CompletableFuture<SessionService.Page> page(int page, int total) {
		return CompletableFuture.completedFuture(new SessionService.Page(List.of("alice"), page, 2, total));
	}

	private Message listing() {
		return messages.session().list(CommandLinks.lines(List.of(Value.nested(messages.session().entry(
				Value.linked(Value.text(uniqueId.toString()), Value.Link.runCommand("/admin-session-info " + uniqueId)),
				Value.text("credential"),
				Value.text("Alice"),
				Value.text("proxy-a")
		)))));
	}

	private static Message pageLine(int total, int page) {
		return Pagination.builder()
				.pageCommand(next -> "/admin-session-list " + next)
				.build()
				.build(total, page, 2)
				.orElseThrow();
	}
}
