package me.whereareiam.identica.provider.credential.pipeline.step.type.authentication;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationCodeAttempt;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

@DisplayName("Credential Authentication Verification Step")
class CredentialAuthenticationVerificationStepTest {
	private static final VerificationMessages VERIFICATION = new GeneratedVerificationMessages();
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

		StepResult result = step().execute(context(), PipelineState.initial()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(VerificationPrompts.CODE, result.getPrompt());
		assertEquals(List.of(MESSAGES.verification().code()), result.getMessages());
		verify(verification).resolveVerification(argThat(request -> accountId.equals(request.getUniqueId())
				&& "credential".equals(request.getProviderId()) && "authentication".equals(request.getPurpose())
				&& request.getCode() == null));
	}

	@DisplayName("Checks the code the command handed to the run")
	@Test
	void hasTheResolutionCheckTheCodeTheCommandHandedToTheRun() {
		resolvesTo(VerificationResolutionResult.of(VerificationResolutionStatus.SATISFIED, null, null, true, false));
		PipelineState state = PipelineState.initial();
		state.put(VerificationCodeAttempt.KEY, new VerificationCodeAttempt("123456"));

		StepResult result = step().execute(context(), state).join();

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		assertFalse(state.has(VerificationCodeAttempt.KEY), "the code must not outlive the step that checked it");
		verify(verification).resolveVerification(argThat(request -> "123456".equals(request.getCode())));
	}

	@DisplayName("Asks again after a wrong code")
	@Test
	void keepsWaitingWithTheInvalidCodeMessageForAWrongCode() {
		resolvesTo(rejected(VerificationChallengeStatus.INVALID));

		StepResult result = step().execute(context(), stateWithCode()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of(VERIFICATION.invalidCode()), result.getMessages());
		assertEquals(VerificationPrompts.CODE, result.getPrompt());
	}

	@DisplayName("Asks again for a code no challenge takes")
	@Test
	void keepsWaitingWithTheNoPendingMessageForACodeNoChallengeTakes() {
		resolvesTo(rejected(VerificationChallengeStatus.EXPIRED));

		StepResult result = step().execute(context(), stateWithCode()).join();

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of(VERIFICATION.noPending()), result.getMessages());
		assertEquals(VerificationPrompts.CODE, result.getPrompt());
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
			binder.bind(VerificationMessages.class).toInstance(VERIFICATION);
			binder.bind(CredentialMessages.class).toInstance(MESSAGES);
		});

		return injector.getInstance(CredentialAuthenticationVerificationStep.class);
	}

	private void resolvesTo(VerificationResolutionResult result) {
		when(verification.resolveVerification(any())).thenReturn(result);
	}

	private static VerificationResolutionResult rejected(VerificationChallengeStatus rejection) {
		return VerificationResolutionResult.builder()
				.status(VerificationResolutionStatus.REJECTED)
				.challengeId("challenge")
				.methodId("totp")
				.required(true)
				.rejection(rejection)
				.build();
	}

	private static PipelineState stateWithCode() {
		PipelineState state = PipelineState.initial();
		state.put(VerificationCodeAttempt.KEY, new VerificationCodeAttempt("000000"));
		return state;
	}

	private AuthContext context() {
		return AuthContext.builder()
				.identity(new ConnectionIdentity("PlayerOne", "127.0.0.1"))
				.provider(ProviderContext.of("credential", "subject", "PlayerOne"))
				.build();
	}
}
