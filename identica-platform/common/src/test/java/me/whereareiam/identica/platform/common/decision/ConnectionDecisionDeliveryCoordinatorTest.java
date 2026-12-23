package me.whereareiam.identica.platform.common.decision;

import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.delivery.DeliveryPayload;
import me.whereareiam.identica.model.delivery.DeliveryRequest;
import me.whereareiam.identica.model.delivery.DeliveryTarget;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.PipelineStateReference;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.service.DeliveryService;
import me.whereareiam.identica.type.messaging.DeliverySemantics;
import me.whereareiam.identica.type.messaging.DeliverySource;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Connection Decision Delivery Coordinator")
class ConnectionDecisionDeliveryCoordinatorTest {
	private static final Message PASSWORD = Message.of("test.password");
	private static final Message HINT = Message.of("test.hint");

	private final DeliveryService deliveries = mock(DeliveryService.class);
	private final PipelineStateStore states = mock(PipelineStateStore.class);
	private final ConnectionIdentity alice = new ConnectionIdentity("Alice", "127.0.0.1");
	private final ConnectionDecisionDeliveryCoordinator coordinator = new ConnectionDecisionDeliveryCoordinator(deliveries, states);

	@BeforeEach
	void aliceWaitsInAJourney() {
		alice.setConnectionUniqueId(UUID.randomUUID());
		PipelineState state = PipelineState.initial();
		state.setPipelineType(PipelineType.REGISTRATION);
		state.put(JourneyStateItem.KEY, new JourneyStateItem("provider", 2));
		when(states.find(PipelineStateReference.from(alice))).thenReturn(Optional.of(state));
	}

	@DisplayName("Queues what a waiting decision tells and asks for, marked with the journey position it belongs to")
	@Test
	void queuesMessagesAndPrompt() {
		Prompt prompt = Prompt.builder().id("test:password").command("login").build();

		coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(prompt, List.of(PASSWORD, HINT)));

		ArgumentCaptor<DeliveryRequest> captor = ArgumentCaptor.forClass(DeliveryRequest.class);
		verify(deliveries).queue(captor.capture());
		DeliveryRequest request = captor.getValue();
		assertEquals(alice.getConnectionUniqueId(), request.getTarget().getConnectionUniqueId());
		assertEquals(List.of(PASSWORD, HINT), request.getPayload().getMessages());
		assertSame(prompt, request.getPayload().getPrompt());
		assertEquals(PipelineType.REGISTRATION, request.getMarker().getPipelineType());
		assertEquals("provider", request.getMarker().getStageId());
		assertEquals(2, request.getMarker().getStepIndex());
	}

	/**
	 * A login asks before the player can see it, and the journey asks again when it resumes: the player is asked once.
	 */
	@DisplayName("Replaces the prompt still queued for the connection and keeps its other deliveries")
	@Test
	void replacesTheQueuedPrompt() {
		DeliveryRequest asked = queued(DeliverySource.INITIAL_PROMPT);
		DeliveryRequest completion = queued(DeliverySource.COMPLETION);
		when(deliveries.pendingForConnection(alice.getConnectionUniqueId())).thenReturn(List.of(asked, completion));

		coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(null, List.of(PASSWORD)));

		InOrder order = inOrder(deliveries);
		order.verify(deliveries).acknowledge(eq(asked.getId()), any());
		order.verify(deliveries).queue(any());
		verify(deliveries, never()).acknowledge(eq(completion.getId()), any());
	}

	@DisplayName("Queues a prompt without messages, which an extension may still show")
	@Test
	void queuesAPromptWithoutMessages() {
		coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(Prompt.builder().id("test:password").command("login").build(), List.of()));

		verify(deliveries).queue(any());
	}

	@DisplayName("Queues nothing for a decision that neither tells nor asks for anything")
	@Test
	void queuesNothingToTell() {
		coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(null, List.of()));

		verify(deliveries, never()).queue(any());
	}

	private static DeliveryRequest queued(DeliverySource source) {
		return DeliveryRequest.builder()
				.id(UUID.randomUUID())
				.source(source)
				.target(DeliveryTarget.builder().build())
				.payload(DeliveryPayload.builder().build())
				.semantics(DeliverySemantics.ONCE)
				.build();
	}
}
