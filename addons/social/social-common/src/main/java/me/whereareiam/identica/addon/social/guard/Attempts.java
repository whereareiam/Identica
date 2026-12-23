package me.whereareiam.identica.addon.social.guard;

import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.addon.social.database.AttemptEntity;
import me.whereareiam.identica.addon.social.database.AttemptEntityColumns;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.InstantSource;
import java.util.UUID;

/**
 * Counts attempts for every proxy of the network together.
 */
@RequiredArgsConstructor
public final class Attempts {
	/** Older attempts count for no {@link Limit}. */
	private static final Duration KEPT = Duration.ofHours(2);

	private final @NotNull EntityAccess<AttemptEntity> attempts;
	private final @NotNull InstantSource clock;

	/**
	 * Tells whether a limit is used up.
	 *
	 * @param limit the limit
	 * @param who whom it counts for, such as a member's id
	 * @return whether nothing more may be tried now
	 */
	public boolean isExhausted(@NotNull Limit limit, @NotNull String who) {
		return attempts.query(AttemptEntityColumns.SUBJECT.is(subject(limit, who))
				.and(AttemptEntityColumns.AT.above(clock.millis() - limit.getPeriod().toMillis()))).count() >= limit.getAmount();
	}

	/**
	 * Counts an attempt.
	 *
	 * @param limit the limit it counts for
	 * @param who whom it counts for
	 */
	public void count(@NotNull Limit limit, @NotNull String who) {
		attempts.delete(AttemptEntityColumns.AT.below(clock.millis() - KEPT.toMillis()));
		attempts.insert(new AttemptEntity(UUID.randomUUID(), subject(limit, who), clock.millis()));
	}

	private static @NotNull String subject(@NotNull Limit limit, @NotNull String who) {
		return limit.getKey() + ":" + who;
	}
}
