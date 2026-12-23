package me.whereareiam.identica.common.attempt;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.lifecycle.RuntimeLifecycle;
import me.whereareiam.identica.lifecycle.StartupPhase;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.scheduler.JobKey;
import me.whereareiam.identica.model.scheduler.Origin;
import me.whereareiam.identica.model.scheduler.PeriodicalRunnableTask;
import me.whereareiam.identica.model.scheduler.Purpose;
import me.whereareiam.identica.persistence.AttemptPersistenceService;
import me.whereareiam.identica.service.Scheduler;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * Deletes the tries that no longer count when Identica starts and every hour.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class AttemptLifecycle implements RuntimeLifecycle {
	private static final JobKey CLEANUP = JobKey.of(Origin.core(AttemptLifecycle.class), Purpose.of("attempt-cleanup"));
	private static final long PERIOD = Duration.ofHours(1).toMillis();

	private final AttemptPersistenceService attempts;
	private final Scheduler scheduler;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.RUNTIME;
	}

	@Override
	public void initialize() {
		scheduler.schedule(PeriodicalRunnableTask.builder()
				.key(CLEANUP)
				.delay(0)
				.period(PERIOD)
				.runnable(this::cleanUp)
				.build(), true);
	}

	@Override
	public void shutdown() {
		scheduler.cancel(CLEANUP);
	}

	private void cleanUp() {
		try {
			attempts.deleteExpired(System.currentTimeMillis());
		} catch (RuntimeException e) {
			Logger.warn(e, "Failed to delete the tries that no longer count");
		}
	}
}
