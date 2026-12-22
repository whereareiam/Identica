package me.whereareiam.identica.provider.credential.command;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.annotation.AvailableWhilePending;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.pipeline.CredentialRegistrationAttempt;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor(onConstructor_ = @Inject)
public class PassCommand {
	private final ConnectionCoordinator connectionCoordinator;
	private final CredentialMessages messages;
	private final DecisionDelivery delivery;

	@AvailableWhilePending
	@Definition("pass")
	@Command("pass <password>")
	public void pass(@NotNull Actor sender, @Argument(value = "password", parserName = "password") String password) {
		if (!(sender instanceof Identity identity)) return;

		handleDecision(identity, advance(identity, new CredentialRegistrationAttempt(password, false)));
	}

	@AvailableWhilePending
	@Definition("passconfirm")
	@Command("passconfirm <password>")
	public void passConfirm(@NotNull Actor sender, @Argument(value = "password", parserName = "password") String repeat) {
		if (!(sender instanceof Identity identity))
			return;

		handleDecision(identity, advance(identity, new CredentialRegistrationAttempt(repeat, true)));
	}

	private void handleDecision(@NotNull Identity identity, ConnectionDecision decision) {
		if (decision == null || decision.getStatus() == null) return;

		delivery.deliver(identity, decision);
		if (decision.getStatus() == ConnectionDecision.Status.NO_PENDING) identity.send(messages.registration().noPending());
	}

	/**
	 * Continues the pending journey with the password the player typed. The pipeline looks for the pending journey
	 * in the connection's turn, after every earlier run has finished, so a password typed before its prompt waits
	 * for the run that shows the prompt instead of being turned away. The pipeline puts the attempt into the state
	 * of the run it starts.
	 */
	private ConnectionDecision advance(@NotNull Identity identity, @NotNull CredentialRegistrationAttempt attempt) {
		AdvanceRequest request = AdvanceRequest.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.identity(identity)
				.input(state -> state.put(CredentialRegistrationAttempt.KEY, attempt))
				.build();
		return connectionCoordinator.advance(request).toCompletableFuture().join();
	}
}
