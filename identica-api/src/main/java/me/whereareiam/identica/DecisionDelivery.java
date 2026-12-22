package me.whereareiam.identica;

import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import org.jetbrains.annotations.NotNull;

/**
 * Shows a player what a decision about their connection says, for a command that resumed a waiting login.
 *
 * <pre>{@code
 * ConnectionDecision decision = coordinator.resume(request).toCompletableFuture().join();
 * delivery.deliver(identity, decision);
 * if (decision.getStatus() == ConnectionDecision.Status.NO_PENDING) identity.send(messages.noPending());
 * }</pre>
 */
public interface DecisionDelivery {
	/**
	 * Opens the prompt of a waiting connection, or sends its texts when it asks for nothing, and disconnects a player
	 * who is refused or has to reconnect. A decision with any other status shows nothing.
	 *
	 * @param identity the player
	 * @param decision the decision about the player's connection
	 */
	void deliver(@NotNull Identity identity, @NotNull ConnectionDecision decision);
}
