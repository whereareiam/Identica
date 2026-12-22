package me.whereareiam.identica.common.messaging;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.model.delivery.DeliveryDispatchContext;
import me.whereareiam.identica.model.delivery.DeliveryPayload;
import me.whereareiam.identica.model.delivery.DeliveryRequest;
import me.whereareiam.identica.model.delivery.DeliveryTarget;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.service.DeliveryStore;
import me.whereareiam.identica.type.messaging.DeliverySemantics;
import me.whereareiam.identica.type.messaging.DeliverySource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

@DisplayName("Default Delivery Service")
class DefaultDeliveryServiceTest {
	@DisplayName("Dispatch waits for the required server before releasing completion payloads")
	@Test
	void dispatchWaitsForRequiredServer() {
		DeliveryStore deliveryStore = mock(DeliveryStore.class);
		DefaultDeliveryService service = new DefaultDeliveryService(
				deliveryStore,
				mock(PipelineStateStore.class),
				mock(PromptService.class)
		);
		TestIdentity identity = new TestIdentity(UUID.randomUUID(), UUID.randomUUID(), "PlayerOne");
		DeliveryRequest request = DeliveryRequest.builder()
				.id(UUID.randomUUID())
				.source(DeliverySource.COMPLETION)
				.target(DeliveryTarget.builder()
						.connectionUniqueId(identity.getConnectionUniqueId())
						.build())
				.payload(DeliveryPayload.builder()
						.completion(DeliveryPayload.CompletionPayload.builder()
								.connectionUniqueId(identity.getConnectionUniqueId())
								.accountUniqueId(identity.getAccountUniqueId())
								.build())
						.build())
				.semantics(DeliverySemantics.ONCE)
				.requiredServer("limbo")
				.createdAt(System.currentTimeMillis())
				.updatedAt(System.currentTimeMillis())
				.build();

		when(deliveryStore.findByConnectionUniqueId(identity.getConnectionUniqueId())).thenReturn(List.of(request));
		when(deliveryStore.findByAccountUniqueId(identity.getAccountUniqueId())).thenReturn(List.of());

		List<DeliveryRequest> wrongServer = service.dispatch(DeliveryDispatchContext.builder()
				.identity(identity)
				.server("hub")
				.build());
		List<DeliveryRequest> rightServer = service.dispatch(DeliveryDispatchContext.builder()
				.identity(identity)
				.server("limbo")
				.build());

		assertEquals(0, wrongServer.size());
		assertEquals(1, rightServer.size());
		assertEquals(request.getId(), rightServer.getFirst().getId());
	}
}
