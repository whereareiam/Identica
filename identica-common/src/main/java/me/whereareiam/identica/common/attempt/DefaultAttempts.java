package me.whereareiam.identica.common.attempt;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.model.attempt.Attempt;
import me.whereareiam.identica.model.attempt.AttemptLimit;
import me.whereareiam.identica.persistence.AttemptPersistenceService;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Counts tries in the database. A failing database fails the try, so it never lets anyone guess without a limit.
 */
@Singleton
public class DefaultAttempts implements Attempts {
	private static final String HASH = "SHA-256";
	/** The shortest wait a refusal names, when the last try that counted stopped counting meanwhile. */
	private static final Duration SHORTEST_WAIT = Duration.ofSeconds(1);

	private final AttemptPersistenceService attempts;
	private final LongSupplier clock;

	@Inject
	public DefaultAttempts(@NotNull AttemptPersistenceService attempts) {
		this(attempts, System::currentTimeMillis);
	}

	public DefaultAttempts(@NotNull AttemptPersistenceService attempts, @NotNull LongSupplier clock) {
		this.attempts = attempts;
		this.clock = clock;
	}

	/**
	 * Stores the try before counting, so of tries made at once each sees the others. When they are more than the
	 * limit still allows, all of them may be refused, but never one too many allowed.
	 */
	@Override
	public @NotNull Attempt take(@NotNull AttemptLimit limit, @NotNull String who) {
		if (!limit.isActive()) return Attempt.unlimited();

		String subject = subject(limit, who);
		UUID attemptId = UUID.randomUUID();
		long now = clock.getAsLong();
		long period = limit.getPeriod().toMillis();
		attempts.insert(attemptId, subject, now, now + period);
		if (attempts.findLatest(subject, now - period, limit.getAmount() + 1).size() <= limit.getAmount())
			return Attempt.counted(attemptId);

		attempts.delete(attemptId);
		Duration retryAfter = retryAfter(limit, who);

		return Attempt.refused(retryAfter.compareTo(SHORTEST_WAIT) < 0 ? SHORTEST_WAIT : retryAfter);
	}

	@Override
	public void giveBack(@NotNull Attempt attempt) {
		if (attempt.getAttemptId() != null) attempts.delete(attempt.getAttemptId());
	}

	@Override
	public void clear(@NotNull AttemptLimit limit, @NotNull String who) {
		attempts.deleteBySubject(subject(limit, who));
	}

	@Override
	public @NotNull Duration retryAfter(@NotNull AttemptLimit limit, @NotNull String who) {
		if (!limit.isActive()) return Duration.ZERO;

		long now = clock.getAsLong();
		long period = limit.getPeriod().toMillis();
		List<Long> latest = attempts.findLatest(subject(limit, who), now - period, limit.getAmount());
		if (latest.size() < limit.getAmount()) return Duration.ZERO;

		// Rounded up to whole seconds, which is what players are told, so nobody is sent back too early.
		return Duration.ofSeconds(Math.ceilDiv(latest.getLast() + period - now, 1000L));
	}

	private static @NotNull String subject(@NotNull AttemptLimit limit, @NotNull String who) {
		try {
			byte[] hash = MessageDigest.getInstance(HASH).digest((limit.getName() + ":" + who).getBytes(StandardCharsets.UTF_8));

			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Every Java runtime supports " + HASH, e);
		}
	}
}
