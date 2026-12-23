package me.whereareiam.identica.prompt;

import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Shows a whole question its own way, such as an addon that asks in a dialog: it gets the prompt with every text that
 * asks and returns one display for all of them.
 *
 * <pre>{@code
 * prompts.presenters().register((identity, prompt, messages) -> prompt.getId().equals("example:passphrase")
 *         ? Optional.of(Display.of(new PassphrasePart(prompt, messages)))
 *         : Optional.empty());
 * }</pre>
 *
 * <p>The display is sent through Identica's messenger, so a part the player cannot see yet waits for their client, a
 * part their client cannot show at all is replaced by what its kind names instead, and all of it is taken down when the
 * prompt ends.</p>
 */
@FunctionalInterface
public interface PromptPresenter {
	/**
	 * Returns how a question is shown to a player. It only answers and shows nothing itself: it may be asked to find
	 * out whether a question can be shown at all.
	 *
	 * @param identity the player
	 * @param prompt   what the player is asked for
	 * @param messages the texts that ask, in order, such as what was wrong with the last answer and the question
	 * @return the display shown in place of the texts, or empty to leave the question to another presenter or, when
	 * none shows it, to its texts
	 */
	@NotNull Optional<Display> present(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages);
}
