package me.whereareiam.identica.provider.credential.pipeline.scenario.authentication;

import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.AuthContext;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.CredentialPrompts;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.provider.credential.account.CredentialAccountService;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.event.authentication.AuthenticationAttemptDecision;
import me.whereareiam.identica.provider.credential.event.authentication.AuthenticationAttemptFailedEvent;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.pipeline.CredentialAuthenticationAttempt;
import me.whereareiam.identica.provider.credential.pipeline.step.type.authentication.CredentialAuthenticationPasswordStep;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Credential Authentication Credential Step")
class CredentialAuthenticationCredentialStepTest {
	private final CredentialMessages messages = new GeneratedCredentialMessages();

	@Mock
	private CredentialAccountService accountService;
	@Mock
	private CryptographyService cryptographyService;
	@Mock
	private EventManager eventManager;

	private CredentialAuthenticationPasswordStep step;

	@BeforeEach
	void setUp() {
		step = new CredentialAuthenticationPasswordStep(
				messages,
				this::settings,
				accountService,
				cryptographyService,
				eventManager
		);
	}

	@DisplayName("Successful password authentication continues to later provider steps")
	@Test
	void successfulPasswordAuthenticationContinues() {
		AuthContext context = AuthContext.builder()
				.identity(new ConnectionIdentity("whereareiam", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "whereareiam"))
				.build();
		PipelineState state = PipelineState.initial();
		state.put(CredentialAuthenticationAttempt.KEY, new CredentialAuthenticationAttempt("credential"));
		CredentialAccount account = CredentialAccount.builder()
				.providerId("credential")
				.providerSubject("subject")
				.passwordHash("hash")
				.hashingMethod("bcrypt")
				.build();

		when(accountService.find("subject")).thenReturn(Optional.of(account));
		when(cryptographyService.verify(account, "credential")).thenReturn(true);

		StepResult result = step.execute(context, state).join();

		assertEquals(StepResult.StepStatus.CONTINUE, result.getStatus());
		assertTrue(state.get(CredentialAuthenticationAttempt.KEY).isEmpty(), "the step takes the attempt out of the run's state");
	}

	@DisplayName("Without a password typed, the step asks for the account's password")
	@Test
	void asksForThePasswordUntilOneIsTyped() {
		AuthContext context = AuthContext.builder()
				.identity(new ConnectionIdentity("whereareiam", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "whereareiam"))
				.build();
		when(accountService.find("subject")).thenReturn(Optional.of(CredentialAccount.builder()
				.providerId("credential")
				.providerSubject("subject")
				.passwordHash("hash")
				.hashingMethod("bcrypt")
				.build()));

		StepResult result = step.execute(context, PipelineState.initial()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(CredentialPrompts.PASSWORD, result.getPrompt());
		assertEquals(List.of(messages.login().prompt()), result.getMessages());
	}

	@DisplayName("A wrong password is asked for again")
	@Test
	void asksAgainAfterAWrongPassword() {
		StepResult result = rejectPassword(null);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(CredentialPrompts.PASSWORD, result.getPrompt());
		assertEquals(List.of(messages.login().invalid()), result.getMessages());
	}

	@DisplayName("A wrong password is asked for again with a warning when few attempts are left")
	@Test
	void warnsWhenFewAttemptsAreLeft() {
		Message warning = messages.login().attemptsRemaining(1);

		StepResult result = rejectPassword(new AuthenticationAttemptDecision(false, null, warning));

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(CredentialPrompts.PASSWORD, result.getPrompt());
		assertEquals(List.of(messages.login().invalid(), warning), result.getMessages());
	}

	@DisplayName("A wrong password with no attempts left refuses the player")
	@Test
	void refusesThePlayerWithoutAttemptsLeft() {
		Message exceeded = messages.login().attemptsExceeded(30);

		StepResult result = rejectPassword(new AuthenticationAttemptDecision(true, exceeded, null));

		assertEquals(StepResult.StepStatus.DENIED, result.getStatus());
		assertEquals(List.of(exceeded), result.getMessages());
	}

	private StepResult rejectPassword(AuthenticationAttemptDecision decision) {
		CredentialAccount account = CredentialAccount.builder()
				.providerId("credential")
				.providerSubject("subject")
				.passwordHash("hash")
				.hashingMethod("bcrypt")
				.build();
		when(accountService.find("subject")).thenReturn(Optional.of(account));
		when(cryptographyService.verify(account, "wrong")).thenReturn(false);
		doAnswer(call -> {
			call.getArgument(0, AuthenticationAttemptFailedEvent.class).setDecision(decision);
			return null;
		}).when(eventManager).call(any(AuthenticationAttemptFailedEvent.class));
		PipelineState state = PipelineState.initial();
		state.put(CredentialAuthenticationAttempt.KEY, new CredentialAuthenticationAttempt("wrong"));

		return step.execute(AuthContext.builder()
				.identity(new ConnectionIdentity("whereareiam", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "whereareiam"))
				.build(), state).join();
	}

	private Engine settings() {
		Engine.Scenarios connection = new Engine.Scenarios();
		Engine.Authentication authentication = new Engine.Authentication();
		authentication.setPipelineTtl(Duration.ofMinutes(5));
		connection.setAuthentication(authentication);

		Engine settings = new Engine();
		settings.setScenarios(connection);
		return settings;
	}
}
