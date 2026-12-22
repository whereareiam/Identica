package me.whereareiam.identica.provider.credential.pipeline.step.type.authentication;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationAttempt;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.AuthContext;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

@DisplayName("Credential Authentication Verification Step")
class CredentialAuthenticationVerificationStepTest {
	private static final Message OWN = Message.of("test.own");
	private static final CredentialMessages MESSAGES = new GeneratedCredentialMessages();

	private final FeatureRegistry features = mock(FeatureRegistry.class);
	private final ProviderLinkPersistenceService links = mock(ProviderLinkPersistenceService.class);
	private final VerificationService verification = mock(VerificationService.class);
	private final UUID accountId = UUID.randomUUID();

	@DisplayName("Completes without verification installed, and looks up no account")
	@Test
	void skipsWithoutVerificationBindingsOrLookingUpAccount() {
		Injector injector = Guice.createInjector(binder -> {
			binder.bind(FeatureRegistry.class).toInstance(features);
			binder.bind(ProviderLinkPersistenceService.class).toInstance(links);
			binder.bind(CredentialMessages.class).toInstance(MESSAGES);
		});

		StepResult result = injector.getInstance(CredentialAuthenticationVerificationStep.class).execute(context(), PipelineState.initial()).join();

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		verifyNoInteractions(links);
	}

	@DisplayName("Asks for the code the account needs")
	@Test
	void preservesRequiredVerificationWhenInstalled() {
		resolvesTo(VerificationResolutionResult.of(VerificationResolutionStatus.WAITING, "challenge", "totp", true, false));

		AuthContext context = context();

		StepResult result = step().execute(context, PipelineState.initial()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(VerificationPrompts.CODE, result.getPrompt());
		assertEquals(List.of(MESSAGES.verification().code()), result.getMessages());
		verify(verification).resolveVerification(argThat(request -> accountId.equals(request.getUniqueId())
				&& "credential".equals(request.getProviderId()) && "authentication".equals(request.getPurpose())
				&& request.getInteraction() == null
				&& context.getConnectionUniqueId().equals(request.getConnectionUniqueId())
				&& "127.0.0.1".equals(request.getAddress())));
	}

	@DisplayName("Checks the code the command handed to the run")
	@Test
	void hasTheResolutionCheckTheCodeTheCommandHandedToTheRun() {
		resolvesTo(VerificationResolutionResult.of(VerificationResolutionStatus.SATISFIED, null, null, true, false));
		PipelineState state = PipelineState.initial();
		state.put(VerificationAttempt.KEY, new VerificationAttempt(code("123456")));

		StepResult result = step().execute(context(), state).join();

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		assertFalse(state.has(VerificationAttempt.KEY), "the code must not outlive the step that checked it");
		verify(verification).resolveVerification(argThat(request -> request.getInteraction() instanceof CodeVerificationInteraction code && "123456".equals(code.getCode())));
	}

	@DisplayName("Asks again after a wrong code")
	@Test
	void keepsWaitingWithTheMessageOfARejectedAnswer() {
		resolvesTo(answered(VerificationResolutionStatus.REJECTED, VerificationProcessDisplay.asking(VerificationPrompts.CODE, OWN)));

		StepResult result = step().execute(context(), stateWithCode()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of(OWN), result.getMessages());
		assertEquals(VerificationPrompts.CODE, result.getPrompt());
	}

	@DisplayName("Waits with the method's own words instead of the code prompt")
	@Test
	void waitsWithTheMethodsOwnMessageInsteadOfTheCodePrompt() {
		resolvesTo(answered(VerificationResolutionStatus.WAITING, VerificationProcessDisplay.of(OWN)));

		StepResult result = step().execute(context(), PipelineState.initial()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of(OWN), result.getMessages());
		assertNull(result.getPrompt());
	}

	@DisplayName("Ends the login with the method's own words when the answer refuses it")
	@Test
	void endsTheLoginWithTheMethodsOwnMessageWhenTheAnswerRefusesIt() {
		resolvesTo(answered(VerificationResolutionStatus.DENIED, VerificationProcessDisplay.of(OWN)));

		StepResult result = step().execute(context(), stateWithCode()).join();

		assertEquals(StepResult.StepStatus.DENIED, result.getStatus());
		assertEquals(List.of(OWN), result.getMessages());
	}

	private CredentialAuthenticationVerificationStep step() {
		when(features.isEnabled("credential", "verification")).thenReturn(true);
		AccountProviderLink link = mock(AccountProviderLink.class);
		when(link.getUniqueId()).thenReturn(accountId);
		when(links.findBySubject("credential", "subject")).thenReturn(Optional.of(link));
		Injector injector = Guice.createInjector(binder -> {
			binder.bind(FeatureRegistry.class).toInstance(features);
			binder.bind(ProviderLinkPersistenceService.class).toInstance(links);
			binder.bind(VerificationService.class).toInstance(verification);
			binder.bind(CredentialMessages.class).toInstance(MESSAGES);
		});

		return injector.getInstance(CredentialAuthenticationVerificationStep.class);
	}

	private void resolvesTo(VerificationResolutionResult result) {
		when(verification.resolveVerification(any())).thenReturn(result);
	}

	private static VerificationResolutionResult answered(VerificationResolutionStatus status, VerificationProcessDisplay display) {
		return VerificationResolutionResult.builder()
				.status(status)
				.challengeId("challenge")
				.methodId("totp")
				.required(true)
				.display(display)
				.build();
	}

	private static CodeVerificationInteraction code(String code) {
		return CodeVerificationInteraction.builder().subjectUniqueId(UUID.randomUUID()).code(code).build();
	}

	private static PipelineState stateWithCode() {
		PipelineState state = PipelineState.initial();
		state.put(VerificationAttempt.KEY, new VerificationAttempt(code("000000")));
		return state;
	}

	private AuthContext context() {
		return AuthContext.builder()
				.connectionUniqueId(UUID.randomUUID())
				.identity(new ConnectionIdentity("PlayerOne", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "PlayerOne"))
				.build();
	}
}
