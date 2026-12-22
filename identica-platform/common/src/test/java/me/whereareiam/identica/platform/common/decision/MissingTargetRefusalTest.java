package me.whereareiam.identica.platform.common.decision;

import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.routing.RoutingTargetMissingEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.routing.RoutingIntent;
import me.whereareiam.identica.platform.common.ReasonTexts;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static me.whereareiam.identica.platform.common.ReasonTexts.reason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Missing Target Refusal")
class MissingTargetRefusalTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Message MISSING = Message.of("test.missing");

	private final EventManager events = mock(EventManager.class);
	private final IdentityService identities = mock(IdentityService.class);
	private final TextService texts = ReasonTexts.service();
	private final RoutingIntent intent = mock(RoutingIntent.class);
	private final MissingTargetRefusal refusal = new MissingTargetRefusal(events, identities, texts);

	@DisplayName("Words the reason a listener disconnects the player with for that player")
	@Test
	void wordsTheReasonForThePlayer() {
		Identity alice = mock(Identity.class);
		when(identities.findByConnectionUniqueId(ALICE)).thenReturn(Optional.of(alice));
		listenerAnswers(true, MISSING);

		assertEquals(Optional.of(reason(MISSING)), find());
		verify(texts).reason(alice, List.of(MISSING));
	}

	@DisplayName("Words the reason in the fallback language for a connection without an identity")
	@Test
	void wordsTheReasonForAnUnknownConnection() {
		when(identities.findByConnectionUniqueId(ALICE)).thenReturn(Optional.empty());
		listenerAnswers(true, MISSING);

		assertEquals(Optional.of(reason(MISSING)), find());
		verify(texts).reason(null, List.of(MISSING));
	}

	@DisplayName("Keeps the player when no listener disconnects them or none gives a reason")
	@Test
	void keepsThePlayer() {
		assertEquals(Optional.empty(), find());

		listenerAnswers(false, MISSING);
		assertEquals(Optional.empty(), find());

		listenerAnswers(true, null);
		assertEquals(Optional.empty(), find());
	}

	@DisplayName("Announces the missing target with the connection, the name and the intent")
	@Test
	void announcesTheMissingTarget() {
		find();

		ArgumentCaptor<RoutingTargetMissingEvent> captor = ArgumentCaptor.forClass(RoutingTargetMissingEvent.class);
		verify(events).call(captor.capture());
		assertEquals(ALICE, captor.getValue().getConnectionUniqueId());
		assertEquals("Alice", captor.getValue().getUsername());
		assertSame(intent, captor.getValue().getIntent());
	}

	private Optional<Component> find() {
		return refusal.find(ALICE, "Alice", intent);
	}

	private void listenerAnswers(boolean disconnect, @Nullable Message message) {
		doAnswer(call -> {
			RoutingTargetMissingEvent event = call.getArgument(0);
			event.setDisconnect(disconnect);
			event.setMessage(message);
			return null;
		}).when(events).call(any(RoutingTargetMissingEvent.class));
	}
}
