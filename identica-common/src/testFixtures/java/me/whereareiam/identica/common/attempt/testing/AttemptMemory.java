package me.whereareiam.identica.common.attempt.testing;

import me.whereareiam.identica.persistence.AttemptPersistenceService;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Keeps tries in memory. Several {@code Attempts} on one memory stand for proxies that share a database.
 */
public final class AttemptMemory implements AttemptPersistenceService {
	private final List<Row> rows = new ArrayList<>();

	@Override
	public synchronized void insert(@NotNull UUID attemptId, @NotNull String subject, long at, long expiresAt) {
		rows.add(new Row(attemptId, subject, at, expiresAt));
	}

	@Override
	public synchronized @NotNull List<Long> findLatest(@NotNull String subject, long after, int limit) {
		return rows.stream()
				.filter(row -> row.subject().equals(subject) && row.at() > after)
				.map(Row::at)
				.sorted(Comparator.reverseOrder())
				.limit(limit)
				.toList();
	}

	@Override
	public synchronized void delete(@NotNull UUID attemptId) {
		rows.removeIf(row -> row.attemptId().equals(attemptId));
	}

	@Override
	public synchronized void deleteBySubject(@NotNull String subject) {
		rows.removeIf(row -> row.subject().equals(subject));
	}

	@Override
	public synchronized void deleteExpired(long now) {
		rows.removeIf(row -> row.expiresAt() < now);
	}

	/**
	 * Returns whom the kept tries count for, as they are stored.
	 */
	public synchronized @NotNull List<String> subjects() {
		return rows.stream().map(Row::subject).toList();
	}

	private record Row(UUID attemptId, String subject, long at, long expiresAt) {
	}
}
