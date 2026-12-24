package me.whereareiam.identica.addon.dialogs.journey;

import me.whereareiam.identica.addon.dialogs.condition.ConditionMatcher;
import me.whereareiam.identica.addon.dialogs.model.LoadingScreenRule;
import me.whereareiam.identica.addon.dialogs.platform.DialogPlatform;
import me.whereareiam.identica.checkpoint.Checkpoint;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.model.checkpoint.CheckpointRequest;
import me.whereareiam.identica.type.checkpoint.CheckpointPlacement;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

/**
 * Asks players with dialogs before they enter any server: Identica holds the player on the loading screen, the
 * addon shows the dialogs there, and the player enters the server their journey completes on once it has
 * finished. Where the proxy cannot hold the player on the loading screen, Identica holds them on the step's server,
 * where they see the same dialogs in the server's world. It takes the connections of clients that show dialogs, when
 * the addon's {@code loadingScreen} rule asks for them.
 */
public final class DialogsCheckpoint implements Checkpoint {
	/**
	 * ID of the checkpoint.
	 */
	public static final String ID = "dialogs";

	private final DialogPlatform platform;
	private final HeldPlayers held;
	private final Supplier<LoadingScreenRule> rule;

	/**
	 * Creates the checkpoint.
	 *
	 * @param platform the proxy, which tells whether a client shows dialogs
	 * @param held looks after the players it holds
	 * @param rule the current loading-screen rule
	 */
	public DialogsCheckpoint(@NotNull DialogPlatform platform, @NotNull HeldPlayers held, @NotNull Supplier<LoadingScreenRule> rule) {
		this.platform = platform;
		this.held = held;
		this.rule = rule;
	}

	@Override
	public @NotNull String id() {
		return ID;
	}

	@Override
	public @NotNull List<CheckpointPlacement> placements() {
		return List.of(CheckpointPlacement.LOADING_SCREEN, CheckpointPlacement.STEP_SERVER);
	}

	@Override
	public boolean accepts(@NotNull CheckpointRequest request) {
		return platform.supports(request.getConnectionUniqueId()) && ConditionMatcher.onLoadingScreen(rule.get(), request);
	}

	@Override
	public void arrived(@NotNull CheckpointStop stop) {
		held.held(stop);
	}
}
