package me.whereareiam.identica.addon.social.command;

import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.addon.social.link.UnlinkQuestion;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Function;

/**
 * Removes a player's link once they confirmed it, with a verified code where their account needs one. So someone at an
 * unattended game cannot move the link of an account with two-factor verification to a member of their own.
 */
public final class UnlinkCommand extends ProtectedActionCommand<Void> {
	private static final String PURPOSE = "social-unlink";

	private final UnlinkQuestion question;
	private final SessionService sessions;
	private final SessionMessages sessionMessages;
	private final VerificationMessages verificationMessages;

	public UnlinkCommand(
			@NotNull UnlinkQuestion question,
			@NotNull VerificationService verification,
			@NotNull SessionService sessions,
			@NotNull SessionMessages sessionMessages,
			@NotNull VerificationMessages verificationMessages
	) {
		super(verification);
		this.question = question;
		this.sessions = sessions;
		this.sessionMessages = sessionMessages;
		this.verificationMessages = verificationMessages;
	}

	@Override
	protected @NotNull SessionService sessionService() {
		return sessions;
	}

	@Override
	protected @NotNull Message sessionRequired() {
		return sessionMessages.required();
	}

	@Definition("social-link-remove")
	@Command("link remove")
	public void remove(@NotNull Actor sender) {
		answer(sender, account -> {
			Message refusal = question.refusal(account);
			if (refusal == null && requiresStepUp(account)) refusal = prepareStepUp(account, PURPOSE).refusal(verificationMessages);

			return refusal != null ? refusal : question.ask(account);
		});
	}

	@Definition("social-link-remove-confirm")
	@Command("link remove confirm [code]")
	public void confirm(@NotNull Actor sender, @Argument("code") @Nullable String code) {
		answer(sender, account -> {
			if (!question.isOpen(account)) return question.nothingAsked();

			Message refusal = requiresStepUp(account) ? verify(account, code) : null;
			return refusal != null ? refusal : question.confirm(account);
		});
	}

	@Definition("social-link-remove-cancel")
	@Command("link remove cancel")
	public void cancel(@NotNull Actor sender) {
		answer(sender, question::cancel);
	}

	/** Returns why the code does not allow it, or {@code null} when it does. */
	private @Nullable Message verify(UUID account, @Nullable String code) {
		Message refusal = prepareStepUp(account, PURPOSE).refusal(verificationMessages);
		if (refusal != null) return refusal;
		if (code == null || code.isBlank()) return question.codeRequired();

		return confirmStepUp(account, code, PURPOSE).refusal(verificationMessages);
	}

	private void answer(Actor sender, Function<UUID, Message> action) {
		Identity player = requireIdentity(sender, sessionMessages.playerOnly());
		if (player == null || requireCurrentSession(player) == null) return;

		player.send(action.apply(player.getAccountUniqueId()));
	}
}
