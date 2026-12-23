package me.whereareiam.identica.addon.dialogs.testing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.checkpoint.CheckpointRequest;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.journey.step.Step;
import me.whereareiam.identica.type.checkpoint.CheckpointPlacement;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.pipeline.journey.StageType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import static org.mockito.Mockito.mock;

/**
 * A player held at a checkpoint, recording their answers and hand-overs, whose journey waits for a result.
 */
@Getter
@RequiredArgsConstructor
public final class RecordingStop implements CheckpointStop {
	private final @NotNull Identity player;
	private final @NotNull CheckpointPlacement placement;
	private final @Nullable StepResult result;
	private final CompletableFuture<Void> release = new CompletableFuture<>();
	private final List<String> answers = new ArrayList<>();
	private int handOvers;

	@Override
	public @NotNull UUID getConnectionUniqueId() {
		return player.getUniqueId();
	}

	@Override
	public @NotNull Optional<CheckpointRequest> getWaiting() {
		if (result == null) return Optional.empty();

		return Optional.of(new CheckpointRequest(player.getUniqueId(), mock(ScenarioContext.class), PipelineType.AUTHENTICATION,
				StageType.PROVIDER, mock(Step.class), result));
	}

	@Override
	public @NotNull CompletionStage<Boolean> answer(@NotNull String command) {
		answers.add(command);

		return CompletableFuture.completedFuture(true);
	}

	@Override
	public void handOver() {
		handOvers++;
		release.complete(null);
	}

	@Override
	public @NotNull CompletionStage<Void> released() {
		return release;
	}
}
