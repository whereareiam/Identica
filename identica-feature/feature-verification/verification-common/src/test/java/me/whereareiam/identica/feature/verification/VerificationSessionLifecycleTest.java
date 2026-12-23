package me.whereareiam.identica.feature.verification;

import me.whereareiam.identica.event.identity.session.SessionClosedEvent;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.*;

class VerificationSessionLifecycleTest {
	@Test
	void dropsWhatTheAccountWhoseSessionClosedLeftUnfinished() {
		VerificationService service = mock(VerificationService.class);
		VerificationChallengeStore challenges = mock(VerificationChallengeStore.class);
		UUID accountUniqueId = UUID.randomUUID();
		new VerificationSessionLifecycle(service, challenges).onSessionClosed(new SessionClosedEvent(accountUniqueId, null));
		verify(service).cancelPendingEnrollment(accountUniqueId);
		verify(challenges).clearPendingDisable(accountUniqueId);
	}
}
