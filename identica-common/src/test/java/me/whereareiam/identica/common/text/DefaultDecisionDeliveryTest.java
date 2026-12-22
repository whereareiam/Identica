package me.whereareiam.identica.common.text;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Default Decision Delivery")
class DefaultDecisionDeliveryTest {
	private static final List<Message> MESSAGES = List.of(Message.of("test.wrong"), Message.of("test.again"));
	private static final Prompt PROMPT = Prompt.builder().id("test:password").command("login").build();

	private final PromptService prompts = mock(PromptService.class);
	private final TestIdentity identity = spy(new TestIdentity(UUID.randomUUID(), null, "Alice"));
	private final DefaultDecisionDelivery delivery = new DefaultDecisionDelivery(prompts);

	@DisplayName("Opens the prompt of a waiting decision with its texts")
	@Test
	void opensThePrompt() {
		delivery.deliver(identity, ConnectionDecision.waiting(PROMPT, MESSAGES));

		verify(prompts).open(identity, PROMPT, MESSAGES);
		assertEquals(List.of(), identity.getSent());
	}

	@DisplayName("Sends the texts of a waiting decision that asks for nothing")
	@Test
	void sendsTextsWithoutAPrompt() {
		delivery.deliver(identity, ConnectionDecision.waiting(null, MESSAGES));

		assertEquals(MESSAGES, identity.getSent());
		verifyNoInteractions(prompts);
	}

	@DisplayName("Disconnects on a denial and on a needed reconnect, with or without a reason")
	@ParameterizedTest(name = "{0}")
	@MethodSource("refusals")
	void disconnects(ConnectionDecision decision) {
		delivery.deliver(identity, decision);

		verify(identity).disconnect(decision.getMessages());
		assertEquals(List.of(), identity.getSent());
	}

	static Stream<ConnectionDecision> refusals() {
		return Stream.of(MESSAGES, List.<Message>of())
				.flatMap(messages -> Stream.of(ConnectionDecision.deny(messages), ConnectionDecision.requireReconnect(messages)));
	}

	@DisplayName("Leaves the player alone when they may continue or nothing was pending")
	@Test
	void leavesThePlayerAlone() {
		delivery.deliver(identity, ConnectionDecision.allow());
		delivery.deliver(identity, ConnectionDecision.noPending());

		verify(identity, never()).disconnect(any(List.class));
		assertEquals(List.of(), identity.getSent());
	}
}
