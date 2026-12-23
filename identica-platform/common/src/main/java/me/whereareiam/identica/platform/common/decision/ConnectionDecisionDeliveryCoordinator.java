package me.whereareiam.identica.platform.common.decision;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.delivery.DeliveryMarker;
import me.whereareiam.identica.model.delivery.DeliveryPayload;
import me.whereareiam.identica.model.delivery.DeliveryRequest;
import me.whereareiam.identica.model.delivery.DeliveryTarget;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.PipelineStateReference;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.service.DeliveryService;
import me.whereareiam.identica.type.messaging.DeliverySemantics;
import me.whereareiam.identica.type.messaging.DeliverySource;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ConnectionDecisionDeliveryCoordinator {
	private final @NotNull DeliveryService deliveryService;
	private final @NotNull PipelineStateStore pipelineStateStore;

	/**
	 * Queues the prompt of a waiting decision for the connection, marked with the journey position it belongs to. The
	 * prompt is delivered once the player's client joins a server's world or a checkpoint holds the player before one.
	 * A journey that resumes before then asks again, so the prompt replaces one still queued for the connection.
	 *
	 * @param connection connection the decision is for, with its unique ID
	 * @param decision   waiting decision of the connection's pipeline
	 */
	public void queueWaitDecision(@NotNull ConnectionIdentity connection, @NotNull ConnectionDecision decision) {
		UUID connectionUniqueId = Objects.requireNonNull(connection.getConnectionUniqueId(), "connectionUniqueId");
		dropQueuedPrompt(connectionUniqueId);
		if (decision.getPrompt() == null && decision.getMessages().isEmpty()) return;

		PipelineState state = pipelineStateStore.find(PipelineStateReference.from(connection)).orElse(null);
		JourneyStateItem journey = state != null ? state.get(JourneyStateItem.KEY).orElse(null) : null;

		deliveryService.queue(DeliveryRequest.builder()
				.id(UUID.randomUUID())
				.source(DeliverySource.INITIAL_PROMPT)
				.target(DeliveryTarget.builder()
						.connectionUniqueId(connectionUniqueId)
						.accountUniqueId(connection.getAccountUniqueId())
						.build())
				.payload(DeliveryPayload.builder()
						.messages(decision.getMessages())
						.prompt(decision.getPrompt())
						.build())
				.semantics(DeliverySemantics.ONCE)
				.marker(DeliveryMarker.builder()
						.pipelineType(state != null ? state.getPipelineType() : null)
						.stageId(journey != null ? journey.getStageId() : null)
						.stepIndex(journey != null ? journey.getStepIndex() : -1)
						.build())
				.createdAt(System.currentTimeMillis())
				.updatedAt(System.currentTimeMillis())
				.build());
	}

	private void dropQueuedPrompt(@NotNull UUID connectionUniqueId) {
		for (DeliveryRequest request : deliveryService.pendingForConnection(connectionUniqueId))
			if (request.getSource() == DeliverySource.INITIAL_PROMPT) deliveryService.acknowledge(request.getId(), "asked-again");
	}
}
