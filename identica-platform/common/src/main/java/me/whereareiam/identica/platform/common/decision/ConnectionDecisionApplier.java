package me.whereareiam.identica.platform.common.decision;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ConnectionDecisionApplier {
	private final @NotNull ScenarioMessages messages;
	private final @NotNull ConnectionDecisionDeliveryCoordinator deliveryCoordinator;
	private final @NotNull DecisionDelivery delivery;
	private final @NotNull TextService texts;

	/**
	 * Shows the player what a waiting decision asks for, or refuses the player with the reason of the decision.
	 *
	 * @param decision decision of the connection's pipeline
	 * @param identity the player
	 * @param target   where the platform refuses the player
	 */
	public void apply(
			@Nullable ConnectionDecision decision,
			@NotNull Identity identity,
			@NotNull Target target
	) {
		if (decision == null || decision.getStatus() == null) return;

		switch (decision.getStatus()) {
			case WAIT -> delivery.deliver(identity, decision);
			case DENY -> target.deny(reason(identity, decision));
			case REQUIRE_RECONNECT -> target.requireReconnect(reason(identity, decision));
			case ALLOW, NO_PENDING -> {
			}
		}
	}

	public boolean applyOrQueueWait(
			@Nullable ConnectionDecision decision,
			@NotNull Identity identity,
			@NotNull Target target,
			@NotNull ConnectionIdentity connection
	) {
		boolean deferred = deliveryCoordinator.queueWaitDecision(connection, decision);
		if (!deferred)
			apply(decision, identity, target);

		return deferred;
	}

	private @NotNull Component reason(@NotNull Identity identity, @NotNull ConnectionDecision decision) {
		List<Message> reasons = decision.getMessages();

		return texts.reason(identity, reasons.isEmpty() ? List.of(messages.failed(PipelineType.AUTHENTICATION)) : reasons);
	}

	public interface Target {
		void deny(@NotNull Component message);

		void requireReconnect(@NotNull Component message);
	}
}
