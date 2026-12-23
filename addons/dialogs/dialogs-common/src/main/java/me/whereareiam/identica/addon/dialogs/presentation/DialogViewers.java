package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.platform.DialogPlatform;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.type.checkpoint.CheckpointPlacement;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which players see dialogs. A player whose client shows them sees dialogs until they switch to chat, and one reaches
 * the client in a server's world, and on the loading screen while the addon's checkpoint holds the player there.
 */
@RequiredArgsConstructor
public final class DialogViewers {
	private final DialogPlatform platform;
	private final Set<UUID> chat = ConcurrentHashMap.newKeySet();
	private final Set<UUID> inWorld = ConcurrentHashMap.newKeySet();
	private final Map<UUID, CheckpointStop> held = new ConcurrentHashMap<>();

	/**
	 * Tells whether a player is shown dialogs: their client can show them and they did not switch to chat.
	 *
	 * @param connectionUniqueId the player's connection
	 * @return whether the player is shown dialogs
	 */
	public boolean shows(@NotNull UUID connectionUniqueId) {
		return !chat.contains(connectionUniqueId) && platform.supports(connectionUniqueId);
	}

	/**
	 * Tells whether a dialog reaches the player's client now.
	 *
	 * @param connectionUniqueId the player's connection
	 * @return whether a dialog reaches the client now
	 */
	public boolean reaches(@NotNull UUID connectionUniqueId) {
		return inWorld.contains(connectionUniqueId) || isOnLoadingScreen(connectionUniqueId);
	}

	/**
	 * Tells whether the addon's checkpoint holds the player on the loading screen now.
	 *
	 * @param connectionUniqueId the player's connection
	 * @return whether the player is held there
	 */
	public boolean isOnLoadingScreen(@NotNull UUID connectionUniqueId) {
		CheckpointStop stop = held.get(connectionUniqueId);

		return stop != null && stop.getPlacement() == CheckpointPlacement.LOADING_SCREEN;
	}

	/**
	 * Remembers a player the addon's checkpoint holds until the hold ends.
	 *
	 * @param stop the held player
	 */
	public void hold(@NotNull CheckpointStop stop) {
		held.put(stop.getConnectionUniqueId(), stop);
		stop.released().whenComplete((ignored, failure) -> held.remove(stop.getConnectionUniqueId(), stop));
	}

	/**
	 * Lets a player held on the loading screen go on to the step's server, where they answer in chat.
	 *
	 * @param connectionUniqueId the player's connection
	 */
	public void handOver(@NotNull UUID connectionUniqueId) {
		CheckpointStop stop = held.get(connectionUniqueId);
		if (stop == null || stop.getPlacement() != CheckpointPlacement.LOADING_SCREEN || !held.remove(connectionUniqueId, stop)) return;

		stop.handOver();
	}

	/**
	 * Tells that a player's client entered a server's world.
	 *
	 * @param connectionUniqueId the player's connection
	 */
	public void enteredWorld(@NotNull UUID connectionUniqueId) {
		inWorld.add(connectionUniqueId);
	}

	/**
	 * Tells that a player's client left its world for another server's.
	 *
	 * @param connectionUniqueId the player's connection
	 */
	public void leftWorld(@NotNull UUID connectionUniqueId) {
		inWorld.remove(connectionUniqueId);
	}

	@NotNull Optional<CheckpointStop> stop(@NotNull UUID connectionUniqueId) {
		return Optional.ofNullable(held.get(connectionUniqueId));
	}

	void switchToChat(@NotNull UUID connectionUniqueId) {
		chat.add(connectionUniqueId);
	}

	void forget(@NotNull UUID connectionUniqueId) {
		chat.remove(connectionUniqueId);
		inWorld.remove(connectionUniqueId);
		held.remove(connectionUniqueId);
	}
}
