package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.command.SessionBoundCommand;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMethodNames;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelection;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationCommand extends SessionBoundCommand {
	private final VerificationMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationService verificationService;
	private final VerificationMethodNames methodNames;
	private final SessionService sessionService;

	@Override
	protected @NotNull SessionService sessionService() {
		return sessionService;
	}

	@Override
	protected @NotNull Message sessionRequired() {
		return sessionMessages.required();
	}

	@Definition("verification")
	@Command("2fa")
	public void root(@NotNull Actor sender) {
		status(sender);
	}

	@Definition("verification-status")
	@Command("2fa status")
	public void status(@NotNull Actor sender) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null) return;
		if (requireCurrentSession(identity) == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		identity.send(messages.status().body(
				enrollments(verificationService.findEnrollments(accountUniqueId)),
				selections(verificationService.findSelections(accountUniqueId))
		));
	}

	private @NotNull Value enrollments(@NotNull List<VerificationEnrollment> enrollments) {
		if (enrollments.isEmpty()) return Value.nested(messages.status().noEnrollments());

		return CommandLinks.lines(enrollments.stream()
				.<Value>map(enrollment -> Value.nested(enrollment(enrollment)))
				.toList());
	}

	private @NotNull Message enrollment(@NotNull VerificationEnrollment enrollment) {
		String method = methodNames.of(enrollment.getMethodId());
		if (enrollment.getEnabledAt() <= 0L) return messages.status().undatedEnrollment(method);

		return messages.status().enrollment(method, Instant.ofEpochMilli(enrollment.getEnabledAt()));
	}

	private @NotNull Value selections(@NotNull List<VerificationSelection> selections) {
		if (selections.isEmpty()) return Value.nested(messages.status().noSelections());

		return CommandLinks.lines(selections.stream()
				.<Value>map(selection -> Value.nested(messages.status().selection(
						selection.getProviderId(),
						methodNames.of(selection.getMethodId())
				)))
				.toList());
	}
}
