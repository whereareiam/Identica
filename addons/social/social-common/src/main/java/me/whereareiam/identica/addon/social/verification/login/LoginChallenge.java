package me.whereareiam.identica.addon.social.verification.login;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.guard.Attempts;
import me.whereareiam.identica.addon.social.guard.Limit;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeContext;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.interaction.RecoveryCodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.process.VerificationChallengeProcess;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A login that has to be confirmed on the platform the account is linked to. The member says yes or no there; without
 * the platform the player enters a recovery code in the game: nobody gets in because a bot is away.
 */
@RequiredArgsConstructor
public final class LoginChallenge implements VerificationChallengeProcess<LoginChallengeState> {
	private static final String CONFIRM_COMMAND = "verification-confirm";

	private final @NotNull LinkStore links;
	private final @NotNull LoginQuestions questions;
	private final @NotNull Attempts attempts;
	private final @NotNull VerificationRecoveryCodes recoveryCodes;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons commands;
	private final @NotNull IdentityService identities;

	@Override
	public @NotNull Class<LoginChallengeState> stateType() {
		return LoginChallengeState.class;
	}

	@Override
	public @NotNull VerificationChallengeResult<LoginChallengeState> start(@NotNull VerificationChallengeContext<LoginChallengeState> context) {
		// Only a login is a question for the member. Anything else, such as turning the method off, takes a recovery code.
		if (context.getConnectionUniqueId() == null) return VerificationChallengeResult.waiting(new LoginChallengeState(), null);

		String command = commands.line(CONFIRM_COMMAND);
		LinkEntity link = links.find(context.getSubjectUniqueId()).orElse(null);
		if (link == null) return unasked(messages.confirmation().login().unlinked(command));

		String platform = platforms.nameOf(link.getPlatform());
		String member = Member.of(link).key();
		if (!platforms.isReachable(link.getPlatform())) return unasked(messages.confirmation().login().unreachable(platform, command));
		if (attempts.isExhausted(Limit.LOGIN_QUESTION, member)) return unasked(messages.confirmation().login().tooMany(command));

		attempts.count(Limit.LOGIN_QUESTION, member);
		String question = questions.ask(link, context.getConnectionUniqueId(), context.getAddress(), context.getExpiresAt());

		return VerificationChallengeResult.waiting(new LoginChallengeState(question, link.getPlatform()), asking(messages.confirmation().login().message(platform, command)));
	}

	@Override
	public @NotNull VerificationChallengeResult<LoginChallengeState> submit(
			@NotNull VerificationChallengeContext<LoginChallengeState> context,
			@NotNull LoginChallengeState state,
			@NotNull VerificationInteraction interaction
	) {
		if (interaction instanceof LoginAnswer answer) return answered(context, state, answer);

		String code = code(interaction);
		if (code == null) return VerificationChallengeResult.waiting(state, null);
		if (!recoveryCodes.redeem(context.getSubjectUniqueId(), context.getMethodId(), code))
			return VerificationChallengeResult.<LoginChallengeState>builder()
					.status(VerificationChallengeStatus.INVALID)
					.state(state)
					.build();

		questions.answeredInGame(state.getQuestion());
		clearTitle(context.getConnectionUniqueId());
		VerificationChallengeResult<LoginChallengeState> verified = VerificationChallengeResult.verified(state);
		verified.setRecoveryCodeUsed(true);

		return verified;
	}

	private VerificationChallengeResult<LoginChallengeState> answered(
			VerificationChallengeContext<LoginChallengeState> context,
			LoginChallengeState state,
			LoginAnswer answer
	) {
		if (!answer.question().equals(state.getQuestion())) return VerificationChallengeResult.waiting(state, null);
		if (!answer.allowed())
			return VerificationChallengeResult.<LoginChallengeState>builder()
					.status(VerificationChallengeStatus.DENIED)
					.state(state)
					.display(VerificationProcessDisplay.of(messages.confirmation().login().refused(platforms.nameOf(state.getPlatform()))))
					.build();

		if (context.getConnectionUniqueId() != null) questions.confirmed(context.getConnectionUniqueId());
		return VerificationChallengeResult.verified(state);
	}

	private void clearTitle(@Nullable UUID connection) {
		if (connection == null) return;

		identities.findByConnectionUniqueId(connection).ifPresent(player -> player.getAudience().clearTitle());
	}

	private static VerificationChallengeResult<LoginChallengeState> unasked(Message reason) {
		return VerificationChallengeResult.waiting(new LoginChallengeState(), asking(reason));
	}

	private static VerificationProcessDisplay asking(Message text) {
		return VerificationProcessDisplay.asking(VerificationPrompts.CODE, text);
	}

	private static @Nullable String code(VerificationInteraction interaction) {
		String code = switch (interaction) {
			case CodeVerificationInteraction typed -> typed.getCode();
			case RecoveryCodeVerificationInteraction typed -> typed.getCode();
			default -> null;
		};

		return code == null || code.isBlank() ? null : code;
	}
}
