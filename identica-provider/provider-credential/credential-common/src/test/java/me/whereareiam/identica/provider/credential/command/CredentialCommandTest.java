package me.whereareiam.identica.provider.credential.command;

import com.google.inject.Guice;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.model.challenge.VerificationChallengeResult;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollment;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionResult;
import me.whereareiam.identica.feature.verification.type.status.VerificationChallengeStatus;
import me.whereareiam.identica.feature.verification.type.status.VerificationResolutionStatus;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.model.migration.PendingMigration;
import me.whereareiam.identica.model.migration.operation.MigrationConfirm;
import me.whereareiam.identica.model.migration.operation.MigrationRequest;
import me.whereareiam.identica.model.migration.operation.MigrationResult;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.type.migration.MigrationResultStatus;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Credential Command")
class CredentialCommandTest {
	private static final CredentialMessages MESSAGES = new GeneratedCredentialMessages();
	private static final VerificationMessages VERIFICATION = new GeneratedVerificationMessages();
	private static final SessionMessages SESSIONS = new GeneratedSessionMessages();
	private static final Message DENIED = Message.of("test.denied");
	private static final UUID UNIQUE_ID = UUID.randomUUID();

	private final TestIdentity identity = new TestIdentity(UNIQUE_ID, UNIQUE_ID, "PlayerOne");

	@Mock
	private MigrationService migrationService;
	@Mock
	private VerificationService verificationService;
	@Mock
	private SessionService sessionService;

	private CredentialCommand command;

	@BeforeEach
	void setUp() {
		command = Guice.createInjector(binder -> {
			binder.bind(VerificationService.class).toInstance(verificationService);
			binder.bind(VerificationMessages.class).toInstance(VERIFICATION);
			binder.bind(MigrationService.class).toInstance(migrationService);
			binder.bind(SessionService.class).toInstance(sessionService);
			binder.bind(SessionMessages.class).toInstance(SESSIONS);
			binder.bind(CredentialMessages.class).toInstance(MESSAGES);
		}).getInstance(CredentialCommand.class);
	}

	@Test
	@DisplayName("Requests the verification code instead of failing when step-up is required and no input was provided")
	void confirmWithoutInputRequestsVerificationCodeWhenStepUpIsRequired() {
		awaitsConfirmation();
		requiresCode(VerificationResolutionStatus.WAITING);

		command.confirm(identity, null);

		assertEquals(List.of(MESSAGES.move().verificationRequired()), identity.getSent());
		verify(migrationService, never()).confirm(any(MigrationConfirm.class));
	}

	@Test
	@DisplayName("Continues the migration after a successful step-up confirmation code")
	void confirmWithInputContinuesMigrationAfterSuccessfulStepUp() {
		awaitsConfirmation();
		requiresCode(VerificationResolutionStatus.WAITING);
		answersCode(VerificationChallengeResult.verified(null));
		when(migrationService.confirm(any(MigrationConfirm.class))).thenReturn(result(MigrationResultStatus.STARTED));

		command.confirm(identity, "420683");

		ArgumentCaptor<MigrationConfirm> confirm = ArgumentCaptor.forClass(MigrationConfirm.class);
		verify(migrationService).confirm(confirm.capture());
		assertEquals(MESSAGES.move().confirmed(), confirm.getValue().getKickMessage());
		assertEquals(List.of(), identity.getSent());
	}

	@Test
	@DisplayName("Refuses a wrong code without continuing the migration")
	void confirmWithAWrongCodeIsRefused() {
		awaitsConfirmation();
		requiresCode(VerificationResolutionStatus.WAITING);
		answersCode(VerificationChallengeResult.of(VerificationChallengeStatus.INVALID, "challenge", "totp", "credential", true));

		command.confirm(identity, "000000");

		assertEquals(List.of(VERIFICATION.invalidCode()), identity.getSent());
		verify(migrationService, never()).confirm(any(MigrationConfirm.class));
	}

	@Test
	@DisplayName("Asks to select a verification method before a move that needs a code")
	void asksToSelectAMethod() {
		awaitsConfirmation();
		requiresCode(VerificationResolutionStatus.DENIED);
		when(migrationService.request(any())).thenReturn(result(MigrationResultStatus.PENDING_CONFIRMATION));

		command.credential(identity);
		command.confirm(identity, "420683");

		assertEquals(List.of(VERIFICATION.selection().required(), VERIFICATION.selection().required()), identity.getSent());
		verify(migrationService, never()).confirm(any(MigrationConfirm.class));
	}

	@Test
	@DisplayName("Requests the migration under the username a renamed player logs in with")
	void requestsUnderTheUsernameOfTheLogin() {
		identity.setConnectionUsername("Player");
		hasSession();
		when(migrationService.request(any())).thenReturn(result(MigrationResultStatus.FAILED));

		command.credential(identity);

		ArgumentCaptor<MigrationRequest> request = ArgumentCaptor.forClass(MigrationRequest.class);
		verify(migrationService).request(request.capture());
		assertEquals("Player", request.getValue().getUsername());
	}

	@Test
	@DisplayName("Confirms without a code when the provider of the session turned verification off")
	void confirmsWhenCurrentProviderDisablesVerification() {
		awaitsConfirmation();
		enrolled(false);
		when(migrationService.confirm(any())).thenReturn(result(MigrationResultStatus.STARTED));

		command.confirm(identity, null);

		verify(migrationService).confirm(any(MigrationConfirm.class));
		verify(verificationService, never()).resolveVerification(any());
		verify(verificationService).isEnabledForProvider("credential");
	}

	@Test
	@DisplayName("Asks to confirm a move")
	void asksToConfirmTheMove() {
		hasSession();
		when(migrationService.request(any())).thenReturn(result(MigrationResultStatus.PENDING_CONFIRMATION));

		command.credential(identity);

		assertEquals(List.of(MESSAGES.move().confirm()), identity.getSent());
	}

	@Test
	@DisplayName("Asks to confirm a move with a code when the account needs one")
	void asksToConfirmTheMoveWithACode() {
		hasSession();
		hasAccountSession();
		requiresCode(VerificationResolutionStatus.WAITING);
		when(migrationService.request(any())).thenReturn(result(MigrationResultStatus.PENDING_CONFIRMATION));

		command.credential(identity);

		assertEquals(List.of(MESSAGES.move().verificationRequired()), identity.getSent());
	}

	static Stream<Arguments> requestRefusals() {
		return Stream.of(
				arguments(MigrationResultStatus.PENDING_EXISTS, MESSAGES.move().pendingExists()),
				arguments(MigrationResultStatus.ALREADY_PRIMARY, MESSAGES.move().alreadyPrimary()),
				arguments(MigrationResultStatus.PRECHECK_DENIED, DENIED)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("requestRefusals")
	@DisplayName("Tells why a move cannot be requested")
	void tellsWhyAMoveCannotBeRequested(MigrationResultStatus status, Message answer) {
		hasSession();
		when(migrationService.request(any())).thenReturn(MigrationResult.builder().status(status).message(DENIED).build());

		command.credential(identity);

		assertEquals(List.of(answer), identity.getSent());
	}

	static Stream<Arguments> confirmRefusals() {
		return Stream.of(
				arguments(MigrationResultStatus.NO_PENDING, MESSAGES.move().noPending()),
				arguments(MigrationResultStatus.EXPIRED, MESSAGES.move().expired()),
				arguments(MigrationResultStatus.ALREADY_PRIMARY, MESSAGES.move().alreadyPrimary()),
				arguments(MigrationResultStatus.PRECHECK_DENIED, DENIED)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("confirmRefusals")
	@DisplayName("Tells why a move cannot be confirmed")
	void tellsWhyAMoveCannotBeConfirmed(MigrationResultStatus status, Message answer) {
		hasSession();
		when(migrationService.confirm(any())).thenReturn(MigrationResult.builder().status(status).message(DENIED).build());

		command.confirm(identity, null);

		assertEquals(List.of(answer), identity.getSent());
	}

	@Test
	@DisplayName("Tells whether there was a move to cancel")
	void tellsWhetherAMoveWasCancelled() {
		hasSession();
		when(migrationService.cancel(any())).thenReturn(result(MigrationResultStatus.CANCELLED), result(MigrationResultStatus.NO_PENDING));

		command.cancel(identity);
		command.cancel(identity);

		assertEquals(List.of(MESSAGES.move().cancelled(), MESSAGES.move().noPending()), identity.getSent());
	}

	@Test
	@DisplayName("Tells the console that only a player can move their account")
	void refusesTheConsole() {
		Actor console = mock(Actor.class);

		command.credential(console);
		command.confirm(console, null);
		command.cancel(console);

		verify(console, times(3)).send(SESSIONS.playerOnly());
		verifyNoInteractions(migrationService);
	}

	@Test
	@DisplayName("Tells a player without a session that one is required")
	void requiresASession() {
		when(sessionService.findByConnection(eq(UNIQUE_ID), any(SessionConnection.class)))
				.thenReturn(CompletableFuture.completedFuture(Optional.empty()));

		command.credential(identity);

		assertEquals(List.of(SESSIONS.required()), identity.getSent());
		verifyNoInteractions(migrationService);
	}

	private void hasSession() {
		when(sessionService.findByConnection(eq(UNIQUE_ID), any(SessionConnection.class)))
				.thenReturn(CompletableFuture.completedFuture(Optional.of(session())));
	}

	private void hasAccountSession() {
		when(sessionService.findByUniqueId(UNIQUE_ID)).thenReturn(CompletableFuture.completedFuture(Optional.of(session())));
	}

	private void awaitsConfirmation() {
		hasSession();
		hasAccountSession();
		when(migrationService.findPendingMigration(UNIQUE_ID)).thenReturn(Optional.of(PendingMigration.builder()
				.phase(PendingMigration.Phase.CONFIRMATION)
				.build()));
	}

	private void enrolled(boolean verificationEnabled) {
		when(verificationService.findEnrollments(UNIQUE_ID)).thenReturn(List.of(VerificationEnrollment.builder().methodId("totp").build()));
		when(verificationService.isEnabledForProvider(anyString())).thenReturn(verificationEnabled);
	}

	private void requiresCode(VerificationResolutionStatus resolution) {
		enrolled(true);
		when(verificationService.resolveVerification(any()))
				.thenReturn(VerificationResolutionResult.of(resolution, "challenge", "totp", true, false));
	}

	private void answersCode(VerificationChallengeResult<?> result) {
		doReturn(result).when(verificationService).submitChallenge(eq(UNIQUE_ID), eq("credential"), eq("migration-confirm"), any());
	}

	private static MigrationResult result(MigrationResultStatus status) {
		return MigrationResult.builder().status(status).build();
	}

	private static Session session() {
		return Session.builder()
				.uniqueId(UNIQUE_ID)
				.providerId("credential")
				.providerSubject("credential-subject")
				.originalUsername("PlayerOne")
				.effectiveUsername("PlayerOne")
				.build();
	}
}
