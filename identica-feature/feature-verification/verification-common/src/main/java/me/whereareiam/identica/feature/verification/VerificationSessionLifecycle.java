package me.whereareiam.identica.feature.verification;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.identity.session.SessionClosedEvent;
import me.whereareiam.identica.feature.verification.challenge.VerificationChallengeStore;
import org.jetbrains.annotations.NotNull;

/**
 * Drops what a player left unfinished when their session closes: setting a method up, and turning one off. The next
 * code they enter is for logging in again.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class VerificationSessionLifecycle implements EventListener {
	private final VerificationService verificationService;
	private final VerificationChallengeStore challengeStore;

	@IdenticEvent
	public void onSessionClosed(@NotNull SessionClosedEvent event) {
		verificationService.cancelPendingEnrollment(event.getUniqueId());
		challengeStore.clearPendingDisable(event.getUniqueId());
	}
}
