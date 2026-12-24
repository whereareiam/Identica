package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.condition.DialogChooser;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptPresenter;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Asks Identica's questions in the dialogs written for them. A question no dialog asks, and one for a player who is
 * shown no dialogs, stays with its texts.
 */
@RequiredArgsConstructor
public final class QuestionPresenter implements PromptPresenter {
	private final DialogViewers viewers;
	private final DialogChooser chooser;

	@Override
	public @NotNull Optional<Display> present(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		if (!viewers.shows(identity.getUniqueId())) return Optional.empty();

		return chooser.choose(identity, prompt, messages).map(dialog -> DialogPart.question(dialog, prompt, messages));
	}
}
