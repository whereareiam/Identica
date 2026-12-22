package me.whereareiam.identica.provider.credential.command;

import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.common.text.DefaultDecisionDelivery;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * The password commands disconnect a player whose attempt the pipeline denies, whatever the denial says.
 */
@DisplayName("Password Command Denials")
class PasswordCommandDenialTest {
	private static final Message WRONG_PASSWORD = Message.of("test.wrong-password");
	private static final Message JOIN_AGAIN = Message.of("test.join-again");

	private final ConnectionCoordinator coordinator = mock(ConnectionCoordinator.class);
	private final Identity identity = mock(Identity.class);
	private final DecisionDelivery delivery = new DefaultDecisionDelivery(mock(PromptService.class));

	@BeforeEach
	void connectedPlayer() {
		when(identity.getConnectionUniqueId()).thenReturn(UUID.randomUUID());
	}

	static Stream<ConnectionDecision> denials() {
		return Stream.of(
				ConnectionDecision.deny(List.of()),
				ConnectionDecision.deny(WRONG_PASSWORD),
				ConnectionDecision.deny(List.of(WRONG_PASSWORD, JOIN_AGAIN)),
				ConnectionDecision.requireReconnect(List.of()),
				ConnectionDecision.requireReconnect(List.of(JOIN_AGAIN))
		);
	}

	@DisplayName("/login disconnects on a denial with or without a reason")
	@ParameterizedTest(name = "{0}")
	@MethodSource("denials")
	void loginDisconnectsOnDenial(ConnectionDecision decision) {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(decision));

		new LoginCommand(coordinator, new GeneratedCredentialMessages(), delivery).login(identity, "secret");

		verify(identity).disconnect(decision.getMessages());
	}

	@DisplayName("/pass and /passconfirm disconnect on a denial with or without a reason")
	@ParameterizedTest(name = "{0}")
	@MethodSource("denials")
	void passDisconnectsOnDenial(ConnectionDecision decision) {
		when(coordinator.advance(any())).thenReturn(CompletableFuture.completedFuture(decision));
		PassCommand command = new PassCommand(coordinator, new GeneratedCredentialMessages(), delivery);

		command.pass(identity, "secret");
		command.passConfirm(identity, "secret");

		verify(identity, times(2)).disconnect(decision.getMessages());
	}
}
