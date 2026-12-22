package me.whereareiam.identica.provider.credential.command;

import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.common.text.DefaultDecisionDelivery;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.model.auth.request.AdvanceRequest;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.CredentialPrompts;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.provider.credential.pipeline.CredentialRegistrationAttempt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * A player may type {@code /pass} or {@code /passconfirm} while another run of the connection, such as the one that
 * shows the prompt on joining, still holds the journey's state. The command leaves it to the pipeline to find the
 * journey in the connection's turn.
 */
@DisplayName("Pass Command")
class PassCommandTest {
	private final CredentialMessages messages = new GeneratedCredentialMessages();
	private final ConnectionCoordinator coordinator = mock(ConnectionCoordinator.class);
	private final Identity identity = mock(Identity.class);
	private final PromptService prompts = mock(PromptService.class);
	private final PassCommand command = new PassCommand(coordinator, messages, new DefaultDecisionDelivery(prompts));

	@BeforeEach
	void connectedPlayer() {
		when(identity.getConnectionUniqueId()).thenReturn(UUID.randomUUID());
	}

	@DisplayName("Hands a password typed before its prompt to the pipeline instead of looking for the journey itself")
	@Test
	void handsThePasswordToThePipeline() {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(ConnectionDecision.waiting(CredentialPrompts.REPEAT_PASSWORD, List.of(messages.registration().repeatPrompt()))));

		command.pass(identity, "secret");

		CredentialRegistrationAttempt attempt = attempt(advanced());
		assertEquals("secret", attempt.getPassword());
		assertFalse(attempt.isConfirm());
		verify(prompts).open(identity, CredentialPrompts.REPEAT_PASSWORD, List.of(messages.registration().repeatPrompt()));
		verify(identity, never()).send(any());
	}

	@DisplayName("Hands a repeated password typed before its prompt to the pipeline instead of looking for the journey itself")
	@Test
	void handsTheRepeatedPasswordToThePipeline() {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(ConnectionDecision.allow()));

		command.passConfirm(identity, "secret");

		assertTrue(attempt(advanced()).isConfirm());
		verify(identity, never()).send(any());
	}

	@DisplayName("Shows the no-pending message when the pipeline finds no journey")
	@Test
	void showsNoPendingWhenNothingIsPending() {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(ConnectionDecision.noPending()));

		command.pass(identity, "secret");
		command.passConfirm(identity, "secret");

		verify(identity, times(2)).send(messages.registration().noPending());
	}

	private AdvanceRequest advanced() {
		ArgumentCaptor<AdvanceRequest> request = ArgumentCaptor.forClass(AdvanceRequest.class);
		verify(coordinator).advance(request.capture());
		return request.getValue();
	}

	private static CredentialRegistrationAttempt attempt(AdvanceRequest request) {
		PipelineState state = PipelineState.initial();
		request.getInput().applyTo(state);
		return state.get(CredentialRegistrationAttempt.KEY).orElseThrow();
	}
}
