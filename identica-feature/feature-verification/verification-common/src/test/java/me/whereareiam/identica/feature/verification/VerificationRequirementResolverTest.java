package me.whereareiam.identica.feature.verification;

import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeLifecycle;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.selection.VerificationSelection;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.resolution.VerificationRequirementResolver;
import me.whereareiam.identica.feature.verification.state.VerificationChallengeState;
import me.whereareiam.identica.feature.verification.type.UnavailableSelectionPolicy;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.model.provider.ProviderDescriptor;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.type.provider.ProviderState;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class VerificationRequirementResolverTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final UUID CONNECTION = UUID.randomUUID();
	private static final Message OWN = Message.of("test.own");

	private final VerificationRegistry methods = mock(VerificationRegistry.class);
	private final ProviderManager providers = mock(ProviderManager.class);
	private final VerificationPolicyResolver policy = mock(VerificationPolicyResolver.class);
	private final VerificationPersistenceService persistence = mock(VerificationPersistenceService.class);
	private final VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
	private final VerificationChallengeLifecycle lifecycle = mock(VerificationChallengeLifecycle.class);
	private final VerificationMessages messages = new GeneratedVerificationMessages();
	private final VerificationRequirementResolver resolver = new VerificationRequirementResolver(
			persistence,
			challenges,
			policy,
			methods,
			providers,
			lifecycle,
			messages
	);

	@Test
	void advertisedFeatureEnforcesRequiredVerificationWithoutCapabilityMetadata() {
		credentialSupportsRequiredVerification();
		VerificationResolutionRequest request = request(null);

		assertEquals(VerificationResolutionStatus.DENIED, resolver.resolveVerification(request).getStatus());
		verify(persistence).findSelection(request.getUniqueId(), "credential");
		verifyNoInteractions(lifecycle);
	}

	@Test
	void rejectsAWrongCodeAndLeavesTheChallengeWaiting() {
		credentialSupportsRequiredVerification();
		VerificationResolutionRequest request = request("000000");
		doReturn(VerificationChallengeResult.of(VerificationChallengeStatus.INVALID, "challenge", "totp", "credential", true))
				.when(lifecycle).submitChallengeInteraction(eq(request.getUniqueId()), eq("credential"), eq("authentication"), any());

		VerificationResolutionResult result = resolver.resolveVerification(request);

		assertEquals(VerificationResolutionStatus.REJECTED, result.getStatus());
		assertEquals(VerificationChallengeStatus.INVALID, result.getRejection());
		assertEquals("challenge", result.getChallengeId());
		verify(lifecycle).submitChallengeInteraction(eq(request.getUniqueId()), eq("credential"), eq("authentication"),
				argThat(interaction -> interaction instanceof CodeVerificationInteraction code
						&& "000000".equals(code.getCode()) && request.getUniqueId().equals(code.getSubjectUniqueId())));
		verify(persistence, never()).findSelection(any(), any());
	}

	@Test
	void resolvesAVerifiedCodeAsSatisfied() {
		credentialSupportsRequiredVerification();
		VerificationResolutionRequest request = request("123456");
		doReturn(VerificationChallengeResult.of(VerificationChallengeStatus.VERIFIED, "challenge", "totp", "credential", true))
				.when(lifecycle).submitChallengeInteraction(any(UUID.class), any(), any(), any());
		when(challenges.consumeVerified(request.getUniqueId(), "credential", "authentication")).thenReturn(true);

		VerificationResolutionResult result = resolver.resolveVerification(request);

		assertEquals(VerificationResolutionStatus.SATISFIED, result.getStatus());
		assertNull(result.getRejection());
	}

	@Test
	void endsTheLoginWithTheMethodsOwnMessageWhenTheAnswerRefusesIt() {
		credentialSupportsRequiredVerification();
		VerificationChallengeResult<VerificationChallengeState> refused =
				VerificationChallengeResult.of(VerificationChallengeStatus.DENIED, "challenge", "example", "credential", true);
		refused.setDisplay(VerificationProcessDisplay.of(OWN));
		doReturn(refused).when(lifecycle).submitChallengeInteraction(any(UUID.class), any(), any(), any());

		VerificationResolutionResult result = resolver.resolveVerification(request("no"));

		assertEquals(VerificationResolutionStatus.DENIED, result.getStatus());
		assertEquals(List.of(OWN), result.getDisplay().getMessages());
		assertNull(result.getRejection());
	}

	@Test
	void endsTheLoginWhenTooManyCodesWereWrong() {
		credentialSupportsRequiredVerification();
		doReturn(VerificationChallengeResult.limited(Duration.ofSeconds(90)))
				.when(lifecycle).submitChallengeInteraction(any(UUID.class), any(), any(), any());

		VerificationResolutionResult result = resolver.resolveVerification(request("000000"));

		assertEquals(VerificationResolutionStatus.DENIED, result.getStatus());
		assertEquals(List.of(messages.login().tooManyWrongCodes(90)), result.getDisplay().getMessages());
		assertEquals(Duration.ofSeconds(90), result.getRetryAfter());
		assertNull(result.getRejection());
	}

	@Test
	void repeatsTheChallengesOwnMessageWhileTheSameConnectionWaits() {
		credentialSupportsRequiredVerification();
		selectedMethod(mock(VerificationMethod.class));
		VerificationProcessDisplay display = VerificationProcessDisplay.of(OWN);
		when(challenges.findActive(ACCOUNT, "credential", "authentication")).thenReturn(Optional.of(challengeOn(CONNECTION, display)));

		VerificationResolutionResult result = resolver.resolveVerification(request(null));

		assertEquals(VerificationResolutionStatus.WAITING, result.getStatus());
		assertSame(display, result.getDisplay());
		verify(lifecycle, never()).startChallenge(any(), any(), any(), anyBoolean());
	}

	@Test
	void asksAgainWhenAnotherConnectionLogsIn() {
		credentialSupportsRequiredVerification();
		VerificationMethod method = mock(VerificationMethod.class);
		selectedMethod(method);
		when(challenges.findActive(ACCOUNT, "credential", "authentication")).thenReturn(Optional.of(challengeOn(UUID.randomUUID(), null)));
		VerificationResolutionRequest request = request(null);
		doReturn(VerificationChallengeResult.of(VerificationChallengeStatus.WAITING, "second", "example", "credential", true))
				.when(lifecycle).startChallenge(eq(request), any(), eq(method), eq(true));

		assertEquals("second", resolver.resolveVerification(request).getChallengeId());
	}

	@Test
	void turnsAwayAnAnswerFromAConnectionWhoseChallengeWasReplaced() {
		credentialSupportsRequiredVerification();
		when(challenges.findActive(ACCOUNT, "credential", "authentication")).thenReturn(Optional.of(challengeOn(UUID.randomUUID(), null)));

		VerificationResolutionResult result = resolver.resolveVerification(request("123456"));

		assertEquals(VerificationResolutionStatus.REJECTED, result.getStatus());
		assertEquals(VerificationChallengeStatus.EXPIRED, result.getRejection());
		assertEquals(List.of(messages.noPending()), result.getDisplay().getMessages());
		assertEquals(VerificationPrompts.CODE, result.getDisplay().getPrompt());
		verifyNoInteractions(lifecycle);
	}

	private void credentialSupportsRequiredVerification() {
		ProviderDescriptor descriptor = new ProviderDescriptor();
		descriptor.setId("credential");
		descriptor.setSupportedFeatureIds(List.of("verification"));
		InternalProvider provider = InternalProvider.builder().descriptor(descriptor).state(ProviderState.ENABLED).build();
		when(providers.getProviders()).thenReturn(List.of(provider));
		when(policy.resolveProviderPolicy("credential")).thenReturn(new VerificationPolicyResolver.ResolvedProviderPolicy(
				true, true, UnavailableSelectionPolicy.KEEP_LOCKED));
	}

	private static VerificationResolutionRequest request(String code) {
		return VerificationResolutionRequest.builder()
				.uniqueId(ACCOUNT)
				.providerId("credential")
				.purpose("authentication")
				.interaction(code != null ? CodeVerificationInteraction.builder().subjectUniqueId(ACCOUNT).code(code).build() : null)
				.connectionUniqueId(CONNECTION)
				.build();
	}

	private void selectedMethod(VerificationMethod method) {
		when(policy.resolveMethodPolicy("credential", "example"))
				.thenReturn(new VerificationPolicyResolver.ResolvedMethodPolicy(true, true, UnavailableSelectionPolicy.KEEP_LOCKED));
		when(persistence.findSelection(ACCOUNT, "credential"))
				.thenReturn(Optional.of(VerificationSelection.builder().uniqueId(ACCOUNT).providerId("credential").methodId("example").build()));
		when(persistence.findEnrollments(ACCOUNT))
				.thenReturn(List.of(VerificationEnrollment.builder().uniqueId(ACCOUNT).methodId("example").enrollmentId("default").build()));
		when(methods.find("example")).thenReturn(Optional.of(method));
	}

	private static PendingVerificationChallenge challengeOn(UUID connection, VerificationProcessDisplay display) {
		return PendingVerificationChallenge.builder()
				.challengeId("challenge")
				.uniqueId(ACCOUNT)
				.methodId("example")
				.providerId("credential")
				.purpose("authentication")
				.stateType("state")
				.statePayload("{}")
				.connectionUniqueId(connection)
				.display(display)
				.build();
	}
}
