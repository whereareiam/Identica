package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMethodNames;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelection;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Verification Command")
class VerificationCommandTest {
	private final UUID accountUniqueId = UUID.randomUUID();
	private final TestIdentity player = new TestIdentity(UUID.randomUUID(), accountUniqueId, "PlayerOne");
	private final VerificationMessages messages = new GeneratedVerificationMessages();
	private final SessionMessages sessionMessages = new GeneratedSessionMessages();
	private final VerificationService verification = mock(VerificationService.class);
	private final SessionService sessions = mock(SessionService.class);
	private final VerificationCommand command = new VerificationCommand(
			messages,
			sessionMessages,
			verification,
			new VerificationMethodNames(mock(VerificationRegistry.class)),
			sessions
	);

	@BeforeEach
	void logIn() {
		session(Optional.of(Session.builder().uniqueId(accountUniqueId).providerId("credential").build()));
	}

	@DisplayName("Lists the methods the player set up, with the time when it is known, and what each provider uses")
	@Test
	void listsMethodsAndSelections() {
		when(verification.findEnrollments(accountUniqueId)).thenReturn(List.of(
				VerificationEnrollment.builder().methodId("totp").enabledAt(1234L).build(),
				VerificationEnrollment.builder().methodId("mail").build()
		));
		when(verification.findSelections(accountUniqueId)).thenReturn(List.of(
				VerificationSelection.builder().providerId("credential").methodId("totp").build()
		));

		command.status(player);

		VerificationMessages.Status status = messages.status();
		assertEquals(List.of(status.body(
				CommandLinks.lines(List.of(
						Value.nested(status.enrollment("totp", Instant.ofEpochMilli(1234L))),
						Value.nested(status.undatedEnrollment("mail"))
				)),
				CommandLinks.lines(List.of(Value.nested(status.selection("credential", "totp"))))
		)), player.getSent());
	}

	@DisplayName("Says so when the player set no method up")
	@Test
	void tellsThatNothingIsSetUp() {
		when(verification.findEnrollments(accountUniqueId)).thenReturn(List.of());
		when(verification.findSelections(accountUniqueId)).thenReturn(List.of());

		command.status(player);

		VerificationMessages.Status status = messages.status();
		assertEquals(List.of(status.body(Value.nested(status.noEnrollments()), Value.nested(status.noSelections()))), player.getSent());
	}

	@DisplayName("Shows nothing but the missing session to a player who is not logged in")
	@Test
	void needsASession() {
		session(Optional.empty());

		command.status(player);

		assertEquals(List.of(sessionMessages.required()), player.getSent());
	}

	private void session(Optional<Session> session) {
		when(sessions.findByConnection(any(UUID.class), any(SessionConnection.class))).thenReturn(CompletableFuture.completedFuture(session));
	}
}
