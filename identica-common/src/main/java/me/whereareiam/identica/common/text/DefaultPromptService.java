package me.whereareiam.identica.common.text;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.event.scenario.ScenarioResolvedEvent;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptPresenter;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps each player's open prompt with what its texts show.
 */
@Singleton
public class DefaultPromptService implements PromptService, EventListener {
	private final TextService texts;
	private final Provider<CommandService> commands;
	private final PromptPresenters presenters = new PromptPresenters();
	private final Map<UUID, Open> open = new ConcurrentHashMap<>();

	@Inject
	public DefaultPromptService(
			@NotNull TextService texts,
			@NotNull Provider<CommandService> commands,
			@NotNull EventManager eventManager
	) {
		this.texts = texts;
		this.commands = commands;
		eventManager.register(this);
	}

	@Override
	public void open(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		Open asked = new Open(prompt, new Showings());
		Open previous = open.put(identity.getUniqueId(), asked);
		// The prompt is open before it is shown, so a dialog finds the fields it shows.
		show(identity, asked, messages);

		// What the previous prompt showed goes only now, so a dialog shown again replaces itself.
		if (previous != null) previous.showings().close();
	}

	@Override
	public @NotNull Optional<Prompt> find(@NotNull UUID connectionUniqueId) {
		return Optional.ofNullable(open.get(connectionUniqueId)).map(Open::prompt);
	}

	@Override
	public void end(@NotNull UUID connectionUniqueId, @NotNull Prompt prompt) {
		Open current = open.get(connectionUniqueId);
		if (current == null || !current.prompt().getId().equals(prompt.getId())) return;
		if (open.remove(connectionUniqueId, current)) current.showings().close();
	}

	@Override
	public @NotNull Optional<String> answer(@NotNull Prompt prompt, @NotNull Map<String, String> values) {
		return commands.get().commandLine(prompt.getCommand()).map(command -> {
			StringJoiner line = new StringJoiner(" ").add(command);
			for (Prompt.Field field : prompt.getFields())
				line.add(values.getOrDefault(field.getName(), ""));

			return line.toString().strip();
		});
	}

	@Override
	public @NotNull Registry<PromptPresenter> presenters() {
		return presenters;
	}

	@IdenticEvent
	public void onScenarioResolved(@NotNull ScenarioResolvedEvent event) {
		end(event.getConnectionUniqueId());
	}

	@IdenticEvent
	public void onIdentityDetached(@NotNull IdentityDetachedEvent event) {
		end(event.getUniqueId());
	}

	private void show(Identity identity, Open asked, List<Message> messages) {
		Display display = presenters.present(identity, asked.prompt(), messages).orElse(null);
		if (display != null) {
			asked.showings().add(texts.messenger().send(identity, display));
			return;
		}

		for (Message message : messages)
			asked.showings().add(texts.messenger().send(identity, message));
	}

	private void end(UUID connectionUniqueId) {
		Open ended = open.remove(connectionUniqueId);
		if (ended != null) ended.showings().close();
	}

	private record Open(@NotNull Prompt prompt, @NotNull Showings showings) {
	}

	/**
	 * What the texts of one prompt show. A text sent after they were closed, by another prompt that opened meanwhile,
	 * is taken down at once.
	 */
	private static final class Showings {
		private final List<Showing> shown = new ArrayList<>();
		private boolean closed;

		synchronized void add(Showing showing) {
			if (closed) showing.close();
			else shown.add(showing);
		}

		synchronized void close() {
			closed = true;
			shown.forEach(Showing::close);
			shown.clear();
		}
	}
}
