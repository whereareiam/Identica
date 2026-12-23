package me.whereareiam.identica.addon.social.verification.login;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Identity;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Hands the answers of members to the logins that wait for them.
 */
@RequiredArgsConstructor
public final class LoginAnswers {
	/** The bot gives up on an answer after ten seconds. */
	private static final int TIMEOUT_SECONDS = 8;

	private final @NotNull LoginQuestions questions;
	private final @NotNull IdentityService identities;
	private final @NotNull VerificationService verification;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons commands;

	/**
	 * Continues or refuses a login.
	 *
	 * @param platform the id of the member's platform
	 * @param message the member's answer
	 * @return whether the login still waited for it
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder answer(@NotNull String platform, @NotNull BotMessage message) {
		if (message.getAllow() == null || message.getUser() == null) return ActionStatus.NOT_WAITING.result();

		LoginQuestion question = questions.take(message.getQuestion(), new Member(platform, message.getUser())).orElse(null);
		if (question == null) return ActionStatus.NOT_WAITING.result();

		Identity player = identities.findByConnectionUniqueId(question.connection()).orElse(null);
		if (player == null) return ActionStatus.NOT_WAITING.result();

		player.getAudience().clearTitle();
		boolean waited = await(player, new LoginAnswer(question.account(), question.id(), message.getAllow()));

		return (waited ? ActionStatus.OK : ActionStatus.NOT_WAITING).result();
	}

	/**
	 * Tells the player that the bot could not reach the member, so that they do not wait for nothing.
	 *
	 * @param platform the id of the bot's platform
	 * @param message names the question
	 * @return a result nobody is told
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder undelivered(@NotNull String platform, @NotNull BotMessage message) {
		Optional<Identity> player = questions.find(message.getQuestion())
				.filter(question -> question.member().platform().equals(platform))
				.flatMap(question -> identities.findByConnectionUniqueId(question.connection()));
		player.ifPresent(waiting -> {
			waiting.getAudience().clearTitle();
			waiting.send(messages.confirmation().login().unreachable(platforms.nameOf(platform), commands.line("verification-confirm")));
		});

		return ActionStatus.OK.result();
	}

	private boolean await(Identity player, LoginAnswer answer) {
		try {
			return verification.answerLogin(player, answer).toCompletableFuture().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Stopped while a login was being answered", interrupted);
		} catch (ExecutionException | TimeoutException failure) {
			throw new IllegalStateException("The login did not take the answer", failure);
		}
	}
}
