package me.whereareiam.identica.provider.credential.command;

import com.google.inject.Inject;
import com.google.inject.Injector;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.command.ProtectedActionCommand;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.migration.PendingMigration;
import me.whereareiam.identica.model.migration.operation.MigrationCancel;
import me.whereareiam.identica.model.migration.operation.MigrationConfirm;
import me.whereareiam.identica.model.migration.operation.MigrationRequest;
import me.whereareiam.identica.model.migration.operation.MigrationResult;
import me.whereareiam.identica.provider.credential.CredentialConstants;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.type.migration.MigrationCancelScope;
import me.whereareiam.identica.type.migration.MigrationInitiator;
import me.whereareiam.identica.type.migration.MigrationResultStatus;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Moves a player's account to Credential once they confirmed it, with a verified code where their account needs one.
 */
public class CredentialCommand extends ProtectedActionCommand<MigrationRequest> {
	private static final String CONFIRMATION = "migration-confirm";

	private final CredentialMessages messages;
	private final SessionMessages sessionMessages;
	private final VerificationMessages verificationMessages;
	private final MigrationService migrationService;
	private final SessionService sessionService;

	@Inject
	public CredentialCommand(
			CredentialMessages messages,
			SessionMessages sessionMessages,
			MigrationService migrationService,
			SessionService sessionService,
			Injector injector
	) {
		super(injector.getInstance(VerificationService.class));
		this.messages = messages;
		this.sessionMessages = sessionMessages;
		this.verificationMessages = injector.getInstance(VerificationMessages.class);
		this.migrationService = migrationService;
		this.sessionService = sessionService;
	}

	@Override
	protected @NotNull SessionService sessionService() {
		return sessionService;
	}

	@Override
	protected @NotNull Message sessionRequired() {
		return sessionMessages.required();
	}

	@Definition("credential")
	@Command("credential")
	public void credential(@NotNull Actor sender) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null || requireCurrentSession(identity) == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		MigrationResult result = migrationService.request(MigrationRequest.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.accountUniqueId(accountUniqueId)
				.targetProviderId(CredentialConstants.PROVIDER_ID)
				.username(identity.getConnectionUsername())
				.ip(identity.getIp())
				.initiator(MigrationInitiator.USER)
				.initiatorUniqueId(identity.getConnectionUniqueId())
				.build());

		if (result.getStatus() == MigrationResultStatus.PENDING_CONFIRMATION) {
			identity.send(confirmation(accountUniqueId));
			return;
		}

		tell(identity, result);
	}

	@Definition("credential-confirm")
	@Command("credential confirm [input]")
	public void confirm(@NotNull Actor sender, @Argument("input") @Nullable String input) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null || requireCurrentSession(identity) == null) return;
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) return;

		if (needsCode(identity, accountUniqueId)) {
			Message refusal = verify(accountUniqueId, input);
			if (refusal != null) {
				identity.send(refusal);
				return;
			}
		}

		tell(identity, migrationService.confirm(MigrationConfirm.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.kickMessage(messages.move().confirmed())
				.build()));
	}

	@Definition("credential-cancel")
	@Command("credential cancel")
	public void cancel(@NotNull Actor sender) {
		Identity identity = requireIdentity(sender, sessionMessages.playerOnly());
		if (identity == null || requireCurrentSession(identity) == null) return;

		MigrationResult result = migrationService.cancel(MigrationCancel.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.scope(MigrationCancelScope.CONFIRMATION)
				.build());

		identity.send(result.getStatus() == MigrationResultStatus.CANCELLED
				? messages.move().cancelled()
				: messages.move().noPending());
	}

	private @NotNull Message confirmation(@NotNull UUID accountUniqueId) {
		if (!requiresStepUp(accountUniqueId)) return messages.move().confirm();

		return prepareStepUp(accountUniqueId, CONFIRMATION).getStatus() == StepUpPreparation.Status.SELECTION_REQUIRED
				? verificationMessages.selection().required()
				: messages.move().verificationRequired();
	}

	private boolean needsCode(@NotNull Identity identity, @NotNull UUID accountUniqueId) {
		return migrationService.findPendingMigration(identity.getConnectionUniqueId())
				.filter(pending -> pending.getPhase() == PendingMigration.Phase.CONFIRMATION)
				.isPresent() && requiresStepUp(accountUniqueId);
	}

	/** Returns why the code does not allow the move, or {@code null} when it does. */
	private @Nullable Message verify(@NotNull UUID accountUniqueId, @Nullable String code) {
		StepUpPreparation preparation = prepareStepUp(accountUniqueId, CONFIRMATION);
		if (preparation.getStatus() == StepUpPreparation.Status.CURRENT_SESSION_REQUIRED) return verificationMessages.sessionRequired();
		if (preparation.getStatus() == StepUpPreparation.Status.SELECTION_REQUIRED) return verificationMessages.selection().required();
		if (code == null || code.isBlank()) return messages.move().verificationRequired();

		return switch (confirmStepUp(accountUniqueId, code, CONFIRMATION).getStatus()) {
			case INVALID_CODE -> verificationMessages.invalidCode();
			case CURRENT_SESSION_REQUIRED -> verificationMessages.sessionRequired();
			case SELECTION_REQUIRED -> verificationMessages.selection().required();
			case VERIFIED -> null;
		};
	}

	private void tell(@NotNull Identity identity, @NotNull MigrationResult result) {
		Message answer = switch (result.getStatus()) {
			case NO_PENDING -> messages.move().noPending();
			case EXPIRED -> messages.move().expired();
			case PENDING_EXISTS -> messages.move().pendingExists();
			case ALREADY_PRIMARY -> messages.move().alreadyPrimary();
			case PRECHECK_DENIED -> result.getMessage();
			default -> null;
		};
		if (answer != null) identity.send(answer);
	}
}
