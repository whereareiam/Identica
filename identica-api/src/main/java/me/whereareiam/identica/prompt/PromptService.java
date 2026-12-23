package me.whereareiam.identica.prompt;

import me.whereareiam.identica.Registry;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What Identica and its providers ask players for, such as a password. A player has one open prompt at most. It stays
 * open until another prompt replaces it, its owner ends it, the player's journey resolves or the player leaves; what
 * its texts showed, such as a dialog, stays until then. A text sent to the player meanwhile never ends it.
 *
 * <p>A step of a journey does not open its prompt itself: it returns
 * {@link me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult#waiting(Prompt, Message...) waiting}
 * with the prompt, and Identica opens it once the player can be asked. A command that waits for an answer outside a
 * journey opens and ends its own:</p>
 *
 * <pre>{@code
 * prompts.open(identity, CODE, List.of(messages.confirmDisable()));
 * prompts.end(identity.getUniqueId(), CODE);   // the player gave the code
 * }</pre>
 */
public interface PromptService {
	/**
	 * Asks a player for something. The prompt replaces the open one, whose texts are taken down once the new ones are
	 * shown. The first of the {@link #presenters()} that has a display for the question shows it; without one, each
	 * text is shown as the display files say.
	 *
	 * @param identity the player
	 * @param prompt   what the player is asked for
	 * @param messages the texts that ask, shown in order, such as what was wrong with the last answer and the question
	 */
	void open(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages);

	/**
	 * Returns what a player is asked for now, such as for a dialog that shows a field for each value.
	 *
	 * @param connectionUniqueId the player's connection
	 * @return the open prompt, or empty when the player is asked for nothing
	 */
	@NotNull Optional<Prompt> find(@NotNull UUID connectionUniqueId);

	/**
	 * Ends a player's open prompt and takes down what it showed, when it is the given one.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param prompt             the prompt to end; a different open prompt stays
	 */
	void end(@NotNull UUID connectionUniqueId, @NotNull Prompt prompt);

	/**
	 * Builds the command line that answers a prompt: its command as a player types it, see
	 * {@link me.whereareiam.identica.command.CommandService#commandLine(String)}, followed by the values of its fields
	 * in order, without a leading slash.
	 *
	 * @param prompt the prompt
	 * @param values the values by field name
	 * @return the command line, or empty when the prompt's command is not registered
	 */
	@NotNull Optional<String> answer(@NotNull Prompt prompt, @NotNull Map<String, String> values);

	/**
	 * Returns what shows questions another way than their texts, such as in dialogs. The presenter registered last is
	 * asked first. Taking one away leaves what it showed until the prompt ends.
	 *
	 * @return the presenters
	 */
	@NotNull Registry<PromptPresenter> presenters();
}
