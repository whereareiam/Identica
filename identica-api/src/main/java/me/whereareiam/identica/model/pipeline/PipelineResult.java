package me.whereareiam.identica.model.pipeline;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.type.pipeline.PipelineStatus;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Getter
@RequiredArgsConstructor
@SuppressWarnings("unused")
public final class PipelineResult {
	private final @Nullable PipelineState state;
	private final @NotNull PipelineStatus status;
	/**
	 * What the player is told, in order; empty for nothing.
	 */
	private final @NotNull List<Message> messages;
	/**
	 * What the player is asked for while the pipeline waits, or {@code null} for nothing.
	 */
	private final @Nullable Prompt prompt;

	public static @NotNull PipelineResult continueWith() {
		return new PipelineResult(null, PipelineStatus.CONTINUE, List.of(), null);
	}

	public static @NotNull PipelineResult waiting(@Nullable Prompt prompt, @NotNull List<Message> messages) {
		return new PipelineResult(null, PipelineStatus.WAITING, List.copyOf(messages), prompt);
	}

	public static @NotNull PipelineResult complete() {
		return new PipelineResult(null, PipelineStatus.COMPLETE, List.of(), null);
	}

	public static @NotNull PipelineResult failed(@NotNull Message message) {
		return new PipelineResult(null, PipelineStatus.FAILED, List.of(message), null);
	}

	public static @NotNull PipelineResult denied(@NotNull Message message) {
		return new PipelineResult(null, PipelineStatus.DENIED, List.of(message), null);
	}

	public static @NotNull PipelineResult requireReconnect(@NotNull Message message) {
		return new PipelineResult(null, PipelineStatus.REQUIRE_RECONNECT, List.of(message), null);
	}

	public static @NotNull PipelineResult noPending() {
		return new PipelineResult(null, PipelineStatus.NO_PENDING, List.of(), null);
	}

	public static @NotNull PipelineResult fromStepResult(@NotNull StepResult result) {
		PipelineStatus status = switch (result.getStatus()) {
			case CONTINUE -> PipelineStatus.CONTINUE;
			case WAITING -> PipelineStatus.WAITING;
			case COMPLETE -> PipelineStatus.COMPLETE;
			case FAILED -> PipelineStatus.FAILED;
			case DENIED -> PipelineStatus.DENIED;
			case REQUIRE_RECONNECT -> PipelineStatus.REQUIRE_RECONNECT;
			case NO_PENDING -> PipelineStatus.NO_PENDING;
		};
		return new PipelineResult(null, status, result.getMessages(), result.getPrompt());
	}

	public @NotNull PipelineResult withState(@Nullable PipelineState state) {
		return new PipelineResult(state, status, messages, prompt);
	}
}
