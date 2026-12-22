package me.whereareiam.identica.example.provider.command;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.annotation.AvailableWhilePending;
import me.whereareiam.identica.example.provider.ExampleMessages;
import me.whereareiam.identica.example.provider.ExampleProvider;
import me.whereareiam.identica.example.provider.pipeline.ExamplePassphraseAttempt;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /passphrase <passphrase>}: hands the typed passphrase to the player's pending journey. It is marked
 * available while pending, so addons that hold back commands until a player has authenticated let it through.
 */
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ExamplePassphraseCommand {
	private final ConnectionCoordinator connectionCoordinator;
	private final ExampleMessages messages;
	private final DecisionDelivery delivery;

	@AvailableWhilePending
	@Definition(ExampleProvider.PASSPHRASE_COMMAND)
	@Command("passphrase <passphrase>")
	public void passphrase(@NotNull Actor sender, @Argument(value = "passphrase", parserName = "password") String passphrase) {
		if (!(sender instanceof Identity identity)) return;

		// The pipeline looks for the pending journey in the connection's turn, so a passphrase typed before its
		// prompt waits for the run that shows it. Without a pending journey the decision is NO_PENDING.
		AdvanceRequest request = AdvanceRequest.builder()
				.connectionUniqueId(identity.getConnectionUniqueId())
				.identity(identity)
				.input(state -> state.put(ExamplePassphraseAttempt.KEY, new ExamplePassphraseAttempt(passphrase)))
				.build();
		ConnectionDecision decision = connectionCoordinator.advance(request).toCompletableFuture().join();

		delivery.deliver(identity, decision);
		if (decision.getStatus() == ConnectionDecision.Status.NO_PENDING) identity.send(messages.noPending());
	}
}
