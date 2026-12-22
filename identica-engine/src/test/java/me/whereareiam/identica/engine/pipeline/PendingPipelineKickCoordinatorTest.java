package me.whereareiam.identica.engine.pipeline;

import me.whereareiam.identica.common.event.EventController;
import me.whereareiam.identica.engine.pipeline.scenario.PendingPipelineKickCoordinator;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.scenario.authentication.AuthenticationRequiredEvent;
import me.whereareiam.identica.event.scenario.authentication.AuthenticationResolvedEvent;
import me.whereareiam.identica.event.scenario.migration.MigrationRequiredEvent;
import me.whereareiam.identica.event.scenario.migration.MigrationResolvedEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.auth.AuthContext;
import me.whereareiam.identica.model.migration.MigrationContext;
import me.whereareiam.identica.model.scheduler.*;
import me.whereareiam.identica.service.DeliveryService;
import me.whereareiam.identica.service.Scheduler;
import me.whereareiam.identica.text.GeneratedMigrationMessages;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.MigrationMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.type.ScenarioResolution;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Pending Pipeline Kick Coordinator")
class PendingPipelineKickCoordinatorTest {
	private final ScenarioMessages scenarioMessages = new GeneratedScenarioMessages();
	private final MigrationMessages migrationMessages = new GeneratedMigrationMessages();
	@DisplayName("Resolving a pending scenario cancels timeout tasks by stable flow reference")
	@Test
	void resolvedScenarioCancelsPendingKickByStableFlowReference() {
		EventController eventManager = new EventController();
		TestScheduler scheduler = new TestScheduler();
		IdentityService identityService = mock(IdentityService.class);
		DeliveryService deliveryService = mock(DeliveryService.class);
		TestIdentity identity = new TestIdentity(UUID.randomUUID(), UUID.randomUUID(), "PlayerOne");
		when(identityService.findByConnectionUniqueId(identity.getConnectionUniqueId())).thenReturn(Optional.of(identity));

		new PendingPipelineKickCoordinator(
				scenarioMessages,
				migrationMessages,
				identityService,
				deliveryService,
				scheduler,
				eventManager
		);

		UUID connectionUniqueId = identity.getConnectionUniqueId();
		UUID accountUniqueId = UUID.randomUUID();
		AuthContext context = AuthContext.builder()
				.connectionUniqueId(connectionUniqueId)
				.identity(new ConnectionIdentity(accountUniqueId, "PlayerOne", "127.0.0.1"))
				.intendedServer("auth")
				.build();
		long expiresAt = System.currentTimeMillis() + 60_000L;

		eventManager.call(new AuthenticationRequiredEvent(
				connectionUniqueId,
				accountUniqueId,
				context,
				false,
				expiresAt
		));
		assertTrue(scheduler.hasDelayedTasks());

		eventManager.call(new AuthenticationResolvedEvent(
				connectionUniqueId,
				accountUniqueId,
				context,
				ScenarioResolution.COMPLETED,
				true
		));

		assertFalse(scheduler.hasDelayedTasks());
	}

	@DisplayName("Expiring a pending migration queues a next-join cancellation notice")
	@Test
	void expiredMigrationQueuesCancellationNotice() {
		EventController eventManager = new EventController();
		TestScheduler scheduler = new TestScheduler();
		IdentityService identityService = mock(IdentityService.class);
		DeliveryService deliveryService = mock(DeliveryService.class);
		ResolvedListener listener = new ResolvedListener();
		eventManager.register(listener);
		UUID connectionUniqueId = UUID.randomUUID();
		UUID accountUniqueId = UUID.randomUUID();
		TestIdentity identity = new TestIdentity(connectionUniqueId, connectionUniqueId, "PlayerOne");
		identity.setAccountUniqueId(accountUniqueId);
		when(identityService.findByConnectionUniqueId(connectionUniqueId)).thenReturn(Optional.of(identity));

		new PendingPipelineKickCoordinator(
				scenarioMessages,
				migrationMessages,
				identityService,
				deliveryService,
				scheduler,
				eventManager
		);

		MigrationContext context = MigrationContext.builder()
				.connectionUniqueId(connectionUniqueId)
				.identity(new ConnectionIdentity(accountUniqueId, "PlayerOne", "127.0.0.1"))
				.targetProviderId("premium")
				.build();
		eventManager.call(new MigrationRequiredEvent(
				connectionUniqueId,
				accountUniqueId,
				context,
				false,
				System.currentTimeMillis()
		));

		scheduler.runAll();

		verify(deliveryService).queue(argThat(request -> accountUniqueId.equals(request.getTarget().getAccountUniqueId())
				&& List.of(migrationMessages.cancelled()).equals(request.getPayload().getMessages())));
		assertEquals(List.of(scenarioMessages.expired(PipelineType.MIGRATION)), identity.getDisconnectReasons());
		MigrationResolvedEvent resolvedEvent = listener.lastResolved.get();
		assertTrue(resolvedEvent != null
				&& connectionUniqueId.equals(resolvedEvent.getConnectionUniqueId())
				&& accountUniqueId.equals(resolvedEvent.getAccountUniqueId())
				&& resolvedEvent.getReason() == ScenarioResolution.EXPIRED
				&& !resolvedEvent.isSessionOpened());
	}

	private static final class TestScheduler implements Scheduler {
		private final Map<JobKey, DelayedRunnableTask> delayedTasks = new HashMap<>();

		@Override
		public void schedule(RunnableTask runnableTask) {
		}

		@Override
		public void schedule(DelayedRunnableTask runnableTask) {
			delayedTasks.put(runnableTask.getKey(), runnableTask);
		}

		@Override
		public void schedule(PeriodicalRunnableTask runnableTask) {
		}

		@Override
		public void schedule(RunnableTask runnableTask, boolean async) {
			schedule(runnableTask);
		}

		@Override
		public void schedule(DelayedRunnableTask runnableTask, boolean async) {
			schedule(runnableTask);
		}

		@Override
		public void schedule(PeriodicalRunnableTask runnableTask, boolean async) {
			schedule(runnableTask);
		}

		@Override
		public void cancel(JobKey key) {
			delayedTasks.remove(key);
		}

		@Override
		public void cancelByOrigin(Origin origin) {
			delayedTasks.entrySet().removeIf(entry -> entry.getKey().getOrigin().equals(origin));
		}

		private boolean hasDelayedTasks() {
			return !delayedTasks.isEmpty();
		}

		private void runAll() {
			List<DelayedRunnableTask> tasks = new ArrayList<>(delayedTasks.values());
			delayedTasks.clear();
			for (DelayedRunnableTask task : tasks)
				task.getRunnable().run();
		}
	}

	private static final class ResolvedListener implements EventListener {
		private final AtomicReference<MigrationResolvedEvent> lastResolved = new AtomicReference<>();

		@IdenticEvent
		public void onResolved(MigrationResolvedEvent event) {
			lastResolved.set(event);
		}
	}
}
