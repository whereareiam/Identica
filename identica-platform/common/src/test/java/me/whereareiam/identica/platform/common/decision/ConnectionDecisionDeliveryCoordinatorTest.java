package me.whereareiam.identica.platform.common.decision;

import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.delivery.DeliveryRequest;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.PipelineStateReference;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.service.DeliveryService;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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

		assertTrue(coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(prompt, List.of(PASSWORD, HINT))));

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

	@DisplayName("Queues neither a decision that does not wait nor one that tells nothing")
	@Test
	void queuesNothingToTell() {
		assertFalse(coordinator.queueWaitDecision(alice, null));
		assertFalse(coordinator.queueWaitDecision(alice, ConnectionDecision.deny(PASSWORD)));
		assertFalse(coordinator.queueWaitDecision(alice, ConnectionDecision.waiting(null, List.of())));

		verifyNoInteractions(deliveries);
	}
}
