package me.whereareiam.identica.model.pipeline.journey.stage.step;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Getter
@ToString
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class StepResult {
	private final @NotNull StepStatus status;
	/**
	 * What the player is told, in order; empty for nothing.
	 */
	private final @NotNull List<Message> messages;
	/**
	 * What a waiting step asks the player for, or {@code null} when it waits for something else, such as another
	 * proxy, or does not wait.
	 */
	private final @Nullable Prompt prompt;
	private final @Nullable ScenarioContext updatedContext;
	/**
	 * Name of an earlier step of the same stage where the journey continues once the player answers, or
	 * {@code null} to continue at the waiting step.
	 */
	private final @Nullable String resumeStep;

	public static @NotNull StepResult proceed(@Nullable ScenarioContext context) {
		return new StepResult(StepStatus.CONTINUE, List.of(), null, context, null);
	}

	/**
	 * Waits for the player's input. A step may wait while the player still logs in: the journey then sends the player
	 * to the step's server and runs the step again once the player is there, so the message reaches the player.
	 *
	 * <pre>{@code
	 * return StepResult.waiting(PASSWORD, messages.passwordInvalid(), messages.login());
	 * }</pre>
	 *
	 * @param prompt what the player is asked for
	 * @param messages the texts that ask, in order
	 * @return the waiting result
	 */
	public static @NotNull StepResult waiting(@NotNull Prompt prompt, @NotNull Message... messages) {
		return new StepResult(StepStatus.WAITING, List.of(messages), prompt, null, null);
	}

	/**
	 * Waits for something the player is not asked for, such as an answer from outside the proxy.
	 *
	 * @param messages what the player is told meanwhile, in order
	 * @return the waiting result
	 */
	public static @NotNull StepResult waiting(@NotNull Message... messages) {
		return new StepResult(StepStatus.WAITING, List.of(messages), null, null, null);
	}

	/**
	 * Waits for the player's input, and continues the journey at an earlier step of the same stage once it arrives
	 * instead of at the waiting step, such as a registration that asks for a new password after its repetition did
	 * not match. A step the stage does not run before the waiting one leaves the journey at the waiting step.
	 *
	 * @param step the name of the step where the journey continues
	 * @param prompt what the player is asked for
	 * @param messages the texts that ask, in order
	 * @return the waiting result
	 */
	public static @NotNull StepResult waitingAt(@NotNull String step, @NotNull Prompt prompt, @NotNull Message... messages) {
		return new StepResult(StepStatus.WAITING, List.of(messages), prompt, null, step);
	}

	public static @NotNull StepResult complete(@Nullable ScenarioContext context) {
		return new StepResult(StepStatus.COMPLETE, List.of(), null, context, null);
	}

	/**
	 * Ends the step without success, so the journey goes on with its next way when there is one.
	 *
	 * @param messages what the player is told when nothing else is left, in order; without one the scenario's own text
	 * @return the failed result
	 */
	public static @NotNull StepResult failed(@NotNull Message... messages) {
		return new StepResult(StepStatus.FAILED, List.of(messages), null, null, null);
	}

	/**
	 * Refuses the player: the journey ends, whatever else it could try.
	 *
	 * @param messages what the player is told, in order; without one the scenario's own text
	 * @return the denied result
	 */
	public static @NotNull StepResult denied(@NotNull Message... messages) {
		return new StepResult(StepStatus.DENIED, List.of(messages), null, null, null);
	}

	/**
	 * Ends the connection, for the player to join again.
	 *
	 * @param messages what the player is told, in order; without one the scenario's own text
	 * @return the result
	 */
	public static @NotNull StepResult requireReconnect(@NotNull Message... messages) {
		return new StepResult(StepStatus.REQUIRE_RECONNECT, List.of(messages), null, null, null);
	}

	public static @NotNull StepResult noPending() {
		return new StepResult(StepStatus.NO_PENDING, List.of(), null, null, null);
	}

	public enum StepStatus {
		CONTINUE,
		WAITING,
		COMPLETE,
		FAILED,
		DENIED,
		REQUIRE_RECONNECT,
		NO_PENDING
	}
}
