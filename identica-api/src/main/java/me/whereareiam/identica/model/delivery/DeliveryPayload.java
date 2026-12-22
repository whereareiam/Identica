package me.whereareiam.identica.model.delivery;

import lombok.*;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class DeliveryPayload {
	/**
	 * The texts the player is shown, in order; empty for none.
	 */
	@Builder.Default
	private @NotNull List<Message> messages = List.of();
	/**
	 * What the texts ask the player for, or {@code null} when they ask for nothing.
	 */
	private @Nullable Prompt prompt;
	private @Nullable CompletionPayload completion;

	public boolean isEmpty() {
		return messages.isEmpty() && completion == null;
	}

	@Getter
	@ToString
	@NoArgsConstructor
	@AllArgsConstructor
	@Builder(toBuilder = true)
	public static class CompletionPayload {
		private @Nullable UUID connectionUniqueId;
		private @Nullable UUID accountUniqueId;
		private @Nullable PipelineType pipelineType;
	}
}
