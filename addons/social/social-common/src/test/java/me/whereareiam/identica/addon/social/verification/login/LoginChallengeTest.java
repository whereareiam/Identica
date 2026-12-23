package me.whereareiam.identica.addon.social.verification.login;

import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.guard.Limits;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeContext;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.IdentityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("A login that has to be confirmed by the member")
class LoginChallengeTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final UUID CONNECTION = UUID.randomUUID();

	private final AtomicLong now = new AtomicLong(1_000);
	private final LinkStore links = mock(LinkStore.class);
	private final NetworkNews news = mock(NetworkNews.class);
	private final Attempts attempts = new DefaultAttempts(new AttemptMemory());
	private final VerificationRecoveryCodes recoveryCodes = mock(VerificationRecoveryCodes.class);
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final CommandButtons commands = mock(CommandButtons.class);
	private final IdentityService identities = mock(IdentityService.class);
	private final LoginQuestions questions = new LoginQuestions(news, mock(AccountNames.class), () -> Instant.ofEpochMilli(now.get()));
	private final Platforms platforms = mock(Platforms.class);
	private final LoginChallenge challenge = new LoginChallenge(links, questions, attempts, recoveryCodes, platforms,
			messages, commands, identities);

	@BeforeEach
	void linked() {
		when(platforms.nameOf("discord")).thenReturn("Discord");
		when(platforms.isReachable("discord")).thenReturn(true);
		when(commands.line(any())).thenReturn("/2fa confirm");
		when(links.find(ACCOUNT)).thenReturn(Optional.of(LinkEntity.builder().uniqueId(ACCOUNT).platform("discord").userId("1").userName("mossfern").build()));
	}

	@DisplayName("Lets the player in once the member it was asked says yes")
	@Test
	void takesTheAnswer() {
		String question = start().getState().getQuestion();

		assertTrue(questions.take(question, member("2")).isEmpty(), "another member");
		assertTrue(questions.take(question, new Member("telegram", "1")).isEmpty(), "the same id on another platform");
		assertTrue(questions.take(question, member("1")).isPresent());
		assertTrue(questions.take(question, member("1")).isEmpty(), "a second time");

		assertEquals(VerificationChallengeStatus.VERIFIED, answer(question, question, true).getStatus());
		assertTrue(questions.takeConfirmed(CONNECTION));
		assertFalse(questions.takeConfirmed(CONNECTION));
	}

	@DisplayName("Refuses the player with a reason once the member says no")
	@Test
	void refuses() {
		String question = start().getState().getQuestion();

		VerificationChallengeResult<LoginChallengeState> refused = answer(question, question, false);

		assertEquals(VerificationChallengeStatus.DENIED, refused.getStatus());
		assertEquals(List.of(messages.confirmation().login().refused("Discord")), refused.getDisplay().getMessages());
	}

	@DisplayName("Ignores an answer to another login")
	@Test
	void ignoresAnotherAnswer() {
		assertEquals(VerificationChallengeStatus.WAITING, answer("this", "another", true).getStatus());
		assertEquals(VerificationChallengeStatus.WAITING, answer(null, "another", true).getStatus());
	}

	@DisplayName("Takes no answer after the question expired")
	@Test
	void expires() {
		String question = start().getState().getQuestion();
		now.set(10_000);

		assertTrue(questions.take(question, member("1")).isEmpty());
	}

	@DisplayName("Takes no answer for a connection that is gone or was replaced")
	@Test
	void belongsToOneConnection() {
		String first = start().getState().getQuestion();
		String second = start().getState().getQuestion();
		assertTrue(questions.take(first, member("1")).isEmpty());

		questions.left(CONNECTION);

		assertTrue(questions.take(second, member("1")).isEmpty());
		verify(news).loginClosed(member("1"), first, "REPLACED");
		verify(news).loginClosed(member("1"), second, "LEFT");
	}

	@DisplayName("Waits for a recovery code when the bot is away, and lets nobody in")
	@Test
	void waitsWithoutTheBot() {
		when(platforms.isReachable("discord")).thenReturn(false);

		VerificationChallengeResult<LoginChallengeState> started = start();

		assertEquals(VerificationChallengeStatus.WAITING, started.getStatus());
		assertNull(started.getState().getQuestion());
		verify(news, never()).loginQuestion(any(), any(), anyLong());
	}

	@DisplayName("Does not flood the member with questions")
	@Test
	void stopsAsking() {
		for (int i = 0; i < Limits.LOGIN_QUESTION.getAmount(); i++) attempts.take(Limits.LOGIN_QUESTION, "discord:1");

		assertNull(start().getState().getQuestion());
		verify(news, never()).loginQuestion(any(), any(), anyLong());
	}

	@DisplayName("Takes a recovery code and withdraws the question")
	@Test
	void takesARecoveryCode() {
		String question = start().getState().getQuestion();
		when(recoveryCodes.redeem(ACCOUNT, "social", "right")).thenReturn(true);

		assertEquals(VerificationChallengeStatus.INVALID, typed(question, "wrong").getStatus());
		VerificationChallengeResult<LoginChallengeState> verified = typed(question, "right");

		assertEquals(VerificationChallengeStatus.VERIFIED, verified.getStatus());
		assertTrue(verified.isRecoveryCodeUsed());
		assertTrue(questions.take(question, member("1")).isEmpty());
		assertFalse(questions.takeConfirmed(CONNECTION), "the member still has to be told about this login");
		verify(news).loginClosed(member("1"), question, "ANSWERED");
	}

	private static Member member(String user) {
		return new Member("discord", user);
	}

	private VerificationChallengeResult<LoginChallengeState> start() {
		return challenge.start(context().build());
	}

	private VerificationChallengeResult<LoginChallengeState> answer(String asked, String answered, boolean allowed) {
		return challenge.submit(context().build(), new LoginChallengeState(asked, "discord"), new LoginAnswer(ACCOUNT, answered, allowed));
	}

	private VerificationChallengeResult<LoginChallengeState> typed(String question, String code) {
		return challenge.submit(context().build(), new LoginChallengeState(question, "discord"),
				CodeVerificationInteraction.builder().subjectUniqueId(ACCOUNT).code(code).build());
	}

	private static VerificationChallengeContext.VerificationChallengeContextBuilder<LoginChallengeState> context() {
		return VerificationChallengeContext.<LoginChallengeState>builder()
				.challengeId("challenge")
				.subjectUniqueId(ACCOUNT)
				.methodId("social")
				.connectionUniqueId(CONNECTION)
				.address("203.0.113.7")
				.expiresAt(5_000);
	}
}
