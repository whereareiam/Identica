package me.whereareiam.identica.platform.common.decision;

import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.platform.common.ReasonTexts;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static me.whereareiam.identica.platform.common.ReasonTexts.reason;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Connection Decision Applier")
class ConnectionDecisionApplierTest {
	private static final Message WAITING = Message.of("test.waiting");
	private static final Message FIRST = Message.of("test.first");
	private static final Message SECOND = Message.of("test.second");

	private final ScenarioMessages messages = new GeneratedScenarioMessages();
	private final ConnectionDecisionDeliveryCoordinator coordinator = mock(ConnectionDecisionDeliveryCoordinator.class);
	private final DecisionDelivery delivery = mock(DecisionDelivery.class);
	private final TextService texts = ReasonTexts.service();
	private final Identity alice = mock(Identity.class);
	private final TestTarget target = new TestTarget();
	private final ConnectionDecisionApplier applier = new ConnectionDecisionApplier(messages, coordinator, delivery, texts);

	@DisplayName("Delivers a waiting decision to the player and refuses nothing")
	@Test
	void waitDecisionIsDelivered() {
		ConnectionDecision decision = ConnectionDecision.waiting(null, List.of(WAITING));

		applier.apply(decision, alice, target);

		verify(delivery).deliver(alice, decision);
		assertNull(target.denied.get());
		assertNull(target.reconnect.get());
	}

	@DisplayName("Denies through the target with every message, worded for the player")
	@Test
	void denyDecisionUsesTarget() {
		applier.apply(ConnectionDecision.deny(List.of(FIRST, SECOND)), alice, target);

		assertEquals(reason(FIRST, SECOND), target.denied.get());
		assertNull(target.reconnect.get());
		verify(texts).reason(alice, List.of(FIRST, SECOND));
		verifyNoInteractions(delivery);
	}

	@DisplayName("Requires a reconnect through the target with every message, worded for the player")
	@Test
	void reconnectDecisionUsesTarget() {
		applier.apply(ConnectionDecision.requireReconnect(List.of(FIRST, SECOND)), alice, target);

		assertEquals(reason(FIRST, SECOND), target.reconnect.get());
		assertNull(target.denied.get());
		verify(texts).reason(alice, List.of(FIRST, SECOND));
		verifyNoInteractions(delivery);
	}

	@DisplayName("Denies and requires a reconnect with the failed authentication when the decision has no message")
	@Test
	void refusalsWithoutMessagesNameTheFailedAuthentication() {
		applier.apply(ConnectionDecision.deny(List.of()), alice, target);
		applier.apply(ConnectionDecision.requireReconnect(List.of()), alice, target);

		Component failed = reason(messages.failed(PipelineType.AUTHENTICATION));
		assertEquals(failed, target.denied.get());
		assertEquals(failed, target.reconnect.get());
	}

	@DisplayName("Shows a waiting decision later when it is queued, and at once when it is not")
	@Test
	void waitDecisionIsQueuedOrDelivered() {
		ConnectionDecision decision = ConnectionDecision.waiting(null, List.of(WAITING));
		when(coordinator.queueWaitDecision(alice, decision)).thenReturn(true, false);

		assertTrue(applier.applyOrQueueWait(decision, alice, target, alice));
		verifyNoInteractions(delivery);

		assertFalse(applier.applyOrQueueWait(decision, alice, target, alice));
		verify(delivery).deliver(alice, decision);
	}

	private static final class TestTarget implements ConnectionDecisionApplier.Target {
		private final AtomicReference<Component> denied = new AtomicReference<>();
		private final AtomicReference<Component> reconnect = new AtomicReference<>();

		@Override
		public void deny(@NotNull Component message) {
			denied.set(message);
		}

		@Override
		public void requireReconnect(@NotNull Component message) {
			reconnect.set(message);
		}
	}
}
