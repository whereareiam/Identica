package me.whereareiam.identica.adapter.database;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.adapter.database.entity.attempt.AttemptEntity;
import me.whereareiam.identica.adapter.database.entity.attempt.AttemptEntityColumns;
import me.whereareiam.identica.persistence.AttemptPersistenceService;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Keeps counted tries in {@code identica_attempts}.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class DefaultAttemptPersistenceService implements AttemptPersistenceService {
	private final Provider<EntityAccess<AttemptEntity>> attempts;

	@Override
	public void insert(@NotNull UUID attemptId, @NotNull String subject, long at, long expiresAt) {
		attempts.get().insert(new AttemptEntity(attemptId, subject, at, expiresAt));
	}

	@Override
	public @NotNull List<Long> findLatest(@NotNull String subject, long after, int limit) {
		return attempts.get()
				.query(AttemptEntityColumns.SUBJECT.is(subject).and(AttemptEntityColumns.ATTEMPTED_AT.above(after)))
				.orderBy(AttemptEntityColumns.ATTEMPTED_AT.descending())
				.limit(limit)
				.list()
				.stream()
				.map(AttemptEntity::getAttemptedAt)
				.toList();
	}

	@Override
	public void delete(@NotNull UUID attemptId) {
		attempts.get().delete(attemptId);
	}

	@Override
	public void deleteBySubject(@NotNull String subject) {
		attempts.get().delete(AttemptEntityColumns.SUBJECT.is(subject));
	}

	@Override
	public void deleteExpired(long now) {
		attempts.get().delete(AttemptEntityColumns.EXPIRES_AT.below(now));
	}
}
