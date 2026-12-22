package me.whereareiam.identica.feature.verification.model.process;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a verification process shows the player, such as an authenticator app's secret.
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class VerificationProcessDisplay {
	/**
	 * What the player is asked for, or {@code null} for nothing.
	 */
	private final @Nullable Prompt prompt;
	/**
	 * What the player is told, in order.
	 */
	private final @NotNull List<Message> messages;

	/**
	 * Shows texts that ask for nothing.
	 *
	 * @param messages the texts, in order
	 * @return the display
	 */
	public static @NotNull VerificationProcessDisplay of(@NotNull Message... messages) {
		return new VerificationProcessDisplay(null, List.of(messages));
	}

	/**
	 * Asks the player for something.
	 *
	 * @param prompt   what the player is asked for
	 * @param messages the texts that ask, in order
	 * @return the display
	 */
	public static @NotNull VerificationProcessDisplay asking(@NotNull Prompt prompt, @NotNull Message... messages) {
		return new VerificationProcessDisplay(prompt, List.of(messages));
	}

	/**
	 * Waits in a login step with this display, for a provider whose step shows what the method says.
	 *
	 * @return the waiting result
	 */
	public @NotNull StepResult waiting() {
		Message[] texts = messages.toArray(Message[]::new);

		return prompt != null ? StepResult.waiting(prompt, texts) : StepResult.waiting(texts);
	}
}
