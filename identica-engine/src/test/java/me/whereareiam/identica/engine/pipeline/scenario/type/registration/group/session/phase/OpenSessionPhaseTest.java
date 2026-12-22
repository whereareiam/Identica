package me.whereareiam.identica.engine.pipeline.scenario.type.registration.group.session.phase;

import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.session.SessionOpenedEvent;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.identity.session.exception.ConcurrentSessionChangeException;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.pipeline.PipelineResult;
import me.whereareiam.identica.model.registration.RegistrationContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.scenario.type.registration.SessionState;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.type.pipeline.PipelineStatus;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Open Session Phase (registration)")
class OpenSessionPhaseTest {
	private final SessionService sessions = mock(SessionService.class);
	private final EventManager events = mock(EventManager.class);
	private final SessionMessages messages = new GeneratedSessionMessages();
	private final OpenSessionPhase phase = new OpenSessionPhase(sessions, new GeneratedScenarioMessages(), messages, events);

	@DisplayName("A registration that lost its session to another login of the account disconnects with sessions.concurrentChange")
	@Test
	void lostRegistrationRequiresAReconnect() {
		when(sessions.open(any(Session.class)))
				.thenReturn(CompletableFuture.failedFuture(new ConcurrentSessionChangeException(UUID.randomUUID())));

		SessionState state = openSession();

		assertEquals(PipelineStatus.REQUIRE_RECONNECT, state.getResult().getStatus());
		assertEquals(List.of(messages.concurrentChange()), state.getResult().getMessages());
		verify(events, never()).call(any(SessionOpenedEvent.class));
	}

	@DisplayName("A session the service refuses denies the registration with the concurrent-login message")
	@Test
	void refusedSessionDeniesTheRegistration() {
		when(sessions.open(any(Session.class))).thenReturn(CompletableFuture.completedFuture(null));

		SessionState state = openSession();

		assertEquals(PipelineStatus.DENIED, state.getResult().getStatus());
		assertEquals(List.of(messages.concurrentLoginRefused()), state.getResult().getMessages());
		verify(events, never()).call(any(SessionOpenedEvent.class));
	}

	private SessionState openSession() {
		SessionState state = new SessionState();
		state.setResult(PipelineResult.complete());
		state.setContext(mock(RegistrationContext.class));
		state.setSession(mock(Session.class));
		PipelineState pipelineState = PipelineState.initial();
		pipelineState.setPipelineType(PipelineType.REGISTRATION);

		phase.execute(pipelineState, state).toCompletableFuture().join();

		return state;
	}
}
