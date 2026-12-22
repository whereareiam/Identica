package me.whereareiam.identica.common.routing;

import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.routing.RoutingTargetMissingEvent;
import me.whereareiam.identica.model.routing.RoutingEndpoint;
import me.whereareiam.identica.model.routing.RoutingIntent;
import me.whereareiam.identica.model.routing.attempt.RoutingAttemptPolicy;
import me.whereareiam.identica.model.routing.attempt.RoutingAttemptState;
import me.whereareiam.identica.text.ConnectionMessages;
import me.whereareiam.identica.text.GeneratedConnectionMessages;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.routing.reason.RoutingReason;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@DisplayName("Routing Target Missing Listener")
class RoutingTargetMissingListenerTest {
	private final ConnectionMessages messages = new GeneratedConnectionMessages();
	private final ScenarioMessages scenarioMessages = new GeneratedScenarioMessages();
	private final RoutingTargetMissingListener listener = new RoutingTargetMissingListener(messages, scenarioMessages, mock(EventManager.class));

	@DisplayName("A route of a scenario disconnects with the scenario's text")
	@ParameterizedTest(name = "{0}")
	@EnumSource(PipelineType.class)
	void scenarioMessageIsShown(PipelineType scenario) {
		RoutingTargetMissingEvent event = missing("lobby", scenario);

		listener.onTargetMissing(event);

		assertTrue(event.isDisconnect());
		assertEquals(scenarioMessages.missingServer(scenario), event.getMessage());
	}

	@DisplayName("A route outside any scenario disconnects with the shared text")
	@Test
	void routeWithoutScenarioShowsShared() {
		RoutingTargetMissingEvent event = missing("lobby", null);

		listener.onTargetMissing(event);

		assertTrue(event.isDisconnect());
		assertEquals(messages.missingServer(), event.getMessage());
	}

	@DisplayName("A scenario's text reads as the shared one until an admin words it")
	@Test
	void scenarioTextFollowsTheSharedOne(@TempDir Path folder) {
		TextService texts = new TestTexts(folder).getService();

		assertEquals(
				texts.reason(null, List.of(messages.missingServer())),
				texts.reason(null, List.of(scenarioMessages.missingServer(PipelineType.MIGRATION)))
		);
	}

	@DisplayName("A reason another listener already set is kept")
	@Test
	void earlierReasonIsKept() {
		RoutingTargetMissingEvent event = missing("lobby", PipelineType.AUTHENTICATION);
		event.setMessage(Message.of("test.earlier"));

		listener.onTargetMissing(event);

		assertEquals(Message.of("test.earlier"), event.getMessage());
	}

	@DisplayName("Leaves a route that names no server alone")
	@Test
	void ignoresARouteWithoutAServer() {
		RoutingTargetMissingEvent event = missing(" ", null);

		listener.onTargetMissing(event);

		assertFalse(event.isDisconnect());
		assertNull(event.getMessage());
	}

	private static RoutingTargetMissingEvent missing(String server, PipelineType scenario) {
		UUID connection = UUID.randomUUID();
		RoutingIntent intent = new RoutingIntent(
				UUID.randomUUID(),
				connection,
				new RoutingEndpoint(server),
				RoutingReason.STEP,
				RoutingAttemptPolicy.defaultStep(),
				new RoutingAttemptState(),
				scenario,
				null,
				null,
				null,
				System.currentTimeMillis()
		);

		return new RoutingTargetMissingEvent(connection, "Alice", intent);
	}
}
