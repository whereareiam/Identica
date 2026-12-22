package me.whereareiam.identica.platform.common.stage.login;

import me.whereareiam.identica.model.pipeline.prepare.decision.PrepareDecision;
import me.whereareiam.identica.platform.common.ReasonTexts;
import me.whereareiam.identica.platform.common.stage.InMemoryPrepareStateStore;
import me.whereareiam.identica.text.ConnectionMessages;
import me.whereareiam.identica.text.GeneratedConnectionMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static me.whereareiam.identica.platform.common.ReasonTexts.reason;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Prepared Refusal")
class PreparedRefusalTest {
	private static final String CONNECTION_KEY = "Bob|127.0.0.1|play.example.com|25565";
	private static final Message RESTRICTED = Message.of("test.restricted");

	private final ConnectionMessages messages = new GeneratedConnectionMessages();
	private final UUID uniqueId = UUID.randomUUID();
	private final InMemoryPrepareStateStore store = new InMemoryPrepareStateStore();
	private final PreparedRefusal refusal = new PreparedRefusal(store, messages, ReasonTexts.service());

	@DisplayName("Finds a denial stored by unique ID and forgets it under both keys")
	@Test
	void findsDenialByUniqueId() {
		store.put(uniqueId, CONNECTION_KEY, PrepareDecision.deny(RESTRICTED));

		assertEquals(Optional.of(reason(RESTRICTED)), refusal.find(uniqueId, CONNECTION_KEY));
		assertTrue(store.byUniqueId.isEmpty());
		assertTrue(store.byConnectionKey.isEmpty());
		assertEquals(Optional.empty(), refusal.find(uniqueId, CONNECTION_KEY));
	}

	@DisplayName("Finds a denial by connection key when the unique ID has none")
	@Test
	void findsDenialByConnectionKey() {
		store.put(UUID.randomUUID(), CONNECTION_KEY, PrepareDecision.deny(RESTRICTED));

		assertEquals(Optional.of(reason(RESTRICTED)), refusal.find(uniqueId, CONNECTION_KEY));
		assertTrue(store.byConnectionKey.isEmpty());
	}

	@DisplayName("Refuses a denial without text with the prepare denial message")
	@Test
	void denialWithoutTextUsesPrepareDenialMessage() {
		store.put(uniqueId, CONNECTION_KEY, PrepareDecision.deny(null));

		assertEquals(Optional.of(reason(messages.handshakeDenied())), refusal.find(uniqueId, CONNECTION_KEY));
	}

	@DisplayName("Does not refuse an allowed decision and keeps it for the login")
	@Test
	void allowedDecisionIsNoRefusal() {
		PrepareDecision allowed = PrepareDecision.allow();
		store.put(uniqueId, CONNECTION_KEY, allowed);

		assertEquals(Optional.empty(), refusal.find(uniqueId, CONNECTION_KEY));
		assertEquals(Optional.of(allowed), store.peek(uniqueId));
		assertEquals(Optional.of(allowed), store.peek(CONNECTION_KEY));
	}

	@DisplayName("Does not refuse a connection nothing was stored for")
	@Test
	void nothingStoredIsNoRefusal() {
		assertEquals(Optional.empty(), refusal.find(uniqueId, CONNECTION_KEY));
		assertEquals(Optional.empty(), refusal.find(uniqueId, null));
	}
}
