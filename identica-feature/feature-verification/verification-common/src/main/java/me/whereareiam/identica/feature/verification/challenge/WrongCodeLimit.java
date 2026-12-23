package me.whereareiam.identica.feature.verification.challenge;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.feature.verification.model.challenge.PendingVerificationChallenge;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.resolution.VerificationResolutionRequest;
import me.whereareiam.identica.identity.address.AccountAddressService;
import me.whereareiam.identica.model.attempt.Attempt;
import me.whereareiam.identica.model.attempt.AttemptLimit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

/**
 * Limits how many wrong codes an account's challenges take. Every protected action of an account shares one count.
 * Logins have their own, for each address: whoever guesses elsewhere, or in the game on the account, does not keep its
 * owner from logging in.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class WrongCodeLimit {
	private static final String ACTIONS = "verification-action";
	private static final String LOGINS = "verification-login";

	private final Attempts attempts;
	private final AccountAddressService addresses;
	private final Provider<VerificationSettings> settings;

	/**
	 * Takes a try before the answer is checked.
	 */
	@NotNull Attempt take(@NotNull PendingVerificationChallenge challenge) {
		return attempts.take(limit(challenge.getPurpose()), who(challenge));
	}

	/**
	 * Gives the try of an answer back that was not wrong.
	 */
	void giveBack(@NotNull Attempt attempt) {
		attempts.giveBack(attempt);
	}

	/**
	 * Forgets the wrong codes, because the right one was entered.
	 */
	void clear(@NotNull PendingVerificationChallenge challenge) {
		attempts.clear(limit(challenge.getPurpose()), who(challenge));
	}

	@NotNull Duration retryAfter(@NotNull PendingVerificationChallenge challenge) {
		return attempts.retryAfter(limit(challenge.getPurpose()), who(challenge));
	}

	@NotNull Duration retryAfter(@NotNull VerificationResolutionRequest request) {
		return attempts.retryAfter(limit(request.getPurpose()), who(request.getUniqueId(), request.getPurpose(), request.getAddress()));
	}

	private @NotNull AttemptLimit limit(@Nullable String purpose) {
		VerificationSettings.WrongCodes wrongCodes = settings.get().getWrongCodes();

		return AttemptLimit.of(LoginVerification.isLogin(purpose) ? LOGINS : ACTIONS, wrongCodes.getMaxAttempts(), wrongCodes.getPeriod());
	}

	private @NotNull String who(@NotNull PendingVerificationChallenge challenge) {
		return who(challenge.getUniqueId(), challenge.getPurpose(), challenge.getAddress());
	}

	private @NotNull String who(@NotNull UUID uniqueId, @Nullable String purpose, @Nullable String address) {
		if (!LoginVerification.isLogin(purpose)) return uniqueId.toString();

		return uniqueId + ":" + addresses.groupOf(address).orElse("unknown");
	}
}
