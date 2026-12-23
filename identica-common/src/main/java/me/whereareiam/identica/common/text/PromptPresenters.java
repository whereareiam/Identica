package me.whereareiam.identica.common.text;

import me.whereareiam.identica.Registry;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptPresenter;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The presenters of questions, the one registered last first.
 */
final class PromptPresenters implements Registry<PromptPresenter> {
	private final List<PromptPresenter> presenters = new CopyOnWriteArrayList<>();

	@Override
	public void register(@NotNull PromptPresenter presenter) {
		presenters.addFirst(presenter);
	}

	@Override
	public void unregister(@NotNull PromptPresenter presenter) {
		presenters.remove(presenter);
	}

	@Override
	public @NotNull Set<PromptPresenter> values() {
		return Collections.unmodifiableSet(new LinkedHashSet<>(presenters));
	}

	@NotNull Optional<Display> present(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		return presenters.stream()
				.map(presenter -> presenter.present(identity, prompt, messages))
				.flatMap(Optional::stream)
				.findFirst();
	}
}
