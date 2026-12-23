package me.whereareiam.identica.addon.dialogs.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.presentation.DialogViewers;
import me.whereareiam.identica.addon.dialogs.presentation.OpenDialogs;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.connection.ServerJoinedEvent;
import me.whereareiam.identica.event.connection.ServerSwitchingEvent;
import me.whereareiam.identica.event.step.StepFinishedEvent;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.type.event.EventOrder;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Follows players through Identica: whether a server's world shows them dialogs, and what the steps of a held player's
 * journey wait for. It hears of a joined server before Identica shows what waited for the player, so a dialog among it
 * finds the client ready.
 */
@RequiredArgsConstructor
public final class JourneyListener implements EventListener {
	private final DialogViewers viewers;
	private final OpenDialogs open;
	private final HeldPlayers held;

	@IdenticEvent(EventOrder.LOW)
	public void onServerSwitching(@NotNull ServerSwitchingEvent event) {
		viewers.leftWorld(event.getIdentity().getUniqueId());
	}

	@IdenticEvent(EventOrder.LOW)
	public void onServerJoined(@NotNull ServerJoinedEvent event) {
		UUID connectionUniqueId = event.getIdentity().getUniqueId();
		viewers.enteredWorld(connectionUniqueId);
		open.showAgain(connectionUniqueId);
	}

	@IdenticEvent
	public void onStepFinished(@NotNull StepFinishedEvent event) {
		UUID connectionUniqueId = event.getContext().getConnectionUniqueId();
		if (connectionUniqueId == null || event.getResult().getStatus() != StepResult.StepStatus.WAITING) return;

		held.waits(connectionUniqueId, event.getResult());
	}
}
