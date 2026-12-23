package me.whereareiam.identica.addon.social.command;

import me.whereareiam.identica.addon.social.link.UnlinkQuestion;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Unlinking in the game")
class UnlinkCommandTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final Message QUESTION = Message.of("test.question");
	private static final Message CODE = Message.of("test.code");
	private static final Message REMOVED = Message.of("test.removed");
	private static final Message NOTHING = Message.of("test.nothing");
	private static final Message HELD = Message.of("test.held");

	private final UnlinkQuestion question = mock(UnlinkQuestion.class);
	private final VerificationService verification = mock(VerificationService.class);
	private final SessionService sessions = mock(SessionService.class);
	private final SessionMessages sessionMessages = new GeneratedSessionMessages();
	private final VerificationMessages verificationMessages = new GeneratedVerificationMessages();
	private final Identity player = mock(Identity.class);
	private final UnlinkCommand command = new UnlinkCommand(question, verification, sessions, sessionMessages, verificationMessages);

	@BeforeEach
	void loggedIn() {
		Optional<Session> session = Optional.of(Session.builder().uniqueId(ACCOUNT).providerId("credential").build());
		when(player.getUniqueId()).thenReturn(UUID.randomUUID());
		when(player.getAccountUniqueId()).thenReturn(ACCOUNT);
		when(sessions.findByConnection(eq(ACCOUNT), any())).thenReturn(CompletableFuture.completedFuture(session));
		when(sessions.findByUniqueId(ACCOUNT)).thenReturn(CompletableFuture.completedFuture(session));
		when(question.ask(ACCOUNT)).thenReturn(QUESTION);
		when(question.isOpen(ACCOUNT)).thenReturn(true);
		when(question.codeRequired()).thenReturn(CODE);
		when(question.confirm(ACCOUNT)).thenReturn(REMOVED);
		when(question.nothingAsked()).thenReturn(NOTHING);
	}

	@DisplayName("Takes the confirmation alone from a player without two-factor verification")
	@Test
	void needsNoCode() {
		command.remove(player);
		verify(player).send(QUESTION);

		command.confirm(player, null);
		verify(player).send(REMOVED);
	}

	@DisplayName("Takes the confirmation alone when the provider of the session does not verify")
	@Test
	void followsTheProvider() {
		verifies(VerificationResolutionStatus.WAITING);
		when(verification.isEnabledForProvider("credential")).thenReturn(false);

		command.confirm(player, null);

		verify(player).send(REMOVED);
	}

	@DisplayName("Asks a player with two-factor verification for a code after the question")
	@Test
	void asksForTheCode() {
		verifies(VerificationResolutionStatus.WAITING);

		command.remove(player);
		verify(player).send(QUESTION);
		command.confirm(player, null);
		command.confirm(player, " ");

		verify(player, times(2)).send(CODE);
		verify(question, never()).confirm(any());
	}

	@DisplayName("Keeps the link after a wrong code, and removes it with the right one")
	@Test
	void checksTheCode() {
		verifies(VerificationResolutionStatus.WAITING);
		answers(VerificationChallengeResult.of(VerificationChallengeStatus.INVALID, "challenge", "totp", "credential", false));
		command.confirm(player, "000000");
		verify(player).send(verificationMessages.invalidCode());
		verify(question, never()).confirm(any());

		answers(VerificationChallengeResult.verified(null));
		command.confirm(player, "420683");
		verify(player).send(REMOVED);
	}

	@DisplayName("Sends a player whose provider uses none of their methods to choose one")
	@Test
	void needsASelectedMethod() {
		verifies(VerificationResolutionStatus.SKIPPED);

		command.remove(player);
		command.confirm(player, "420683");

		verify(player, times(2)).send(verificationMessages.selection().required());
		verify(question, never()).ask(any());
		verify(question, never()).confirm(any());
	}

	@DisplayName("Says why the link stays before it asks for anything")
	@Test
	void saysWhyNot() {
		verifies(VerificationResolutionStatus.WAITING);
		when(question.refusal(ACCOUNT)).thenReturn(HELD);

		command.remove(player);

		verify(player).send(HELD);
		verify(question, never()).ask(any());
		verify(verification, never()).resolveVerification(any());
	}

	@DisplayName("Uses up no code when nothing was asked")
	@Test
	void keepsTheCode() {
		verifies(VerificationResolutionStatus.WAITING);
		when(question.isOpen(ACCOUNT)).thenReturn(false);

		command.confirm(player, "420683");

		verify(player).send(NOTHING);
		verify(verification, never()).submitChallenge(any(), any(), any(), any());
	}

	@DisplayName("Is for players who are logged in")
	@Test
	void needsASession() {
		Actor console = mock(Actor.class);
		command.remove(console);
		verify(console).send(sessionMessages.playerOnly());

		when(sessions.findByConnection(eq(ACCOUNT), any())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));
		command.remove(player);
		command.confirm(player, null);
		command.cancel(player);

		verify(player, times(3)).send(sessionMessages.required());
		verifyNoInteractions(question);
	}

	private void verifies(VerificationResolutionStatus status) {
		when(verification.findEnrollments(ACCOUNT)).thenReturn(List.of(VerificationEnrollment.builder().methodId("totp").build()));
		when(verification.isEnabledForProvider("credential")).thenReturn(true);
		when(verification.resolveVerification(any())).thenReturn(VerificationResolutionResult.of(status, "challenge", "totp", false, false));
	}

	private void answers(VerificationChallengeResult<?> result) {
		doReturn(result).when(verification).submitChallenge(eq(ACCOUNT), eq("credential"), eq("social-unlink"), any());
	}
}
