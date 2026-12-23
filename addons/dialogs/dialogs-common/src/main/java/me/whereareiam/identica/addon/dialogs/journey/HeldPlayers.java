package me.whereareiam.identica.addon.dialogs.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.presentation.DialogViewers;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.model.Display;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Looks after the players the addon's checkpoint holds: what waited for them is shown on the loading screen, and a
 * player whose waiting step no dialog shows goes on to the step's server, since nothing else can be read or answered
 * on the loading screen.
 */
@RequiredArgsConstructor
public final class HeldPlayers {
	private final DialogViewers viewers;
	private final IdentityService identities;
	private final PromptService prompts;
	private final Messenger<Actor, Component> messenger;
	private final Supplier<Map<String, Dialog>> dialogs;

	/**
	 * Takes a player Identica holds at the addon's checkpoint.
	 *
	 * @param stop the held player
	 */
	public void held(@NotNull CheckpointStop stop) {
		viewers.hold(stop);
		stop.getWaiting().ifPresent(waiting -> waits(stop.getConnectionUniqueId(), waiting.getResult()));
		identities.findByConnectionUniqueId(stop.getConnectionUniqueId()).ifPresent(messenger::retry);
	}

	/**
	 * Lets a player held on the loading screen go on to the step's server when no dialog shows what a step waits for.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param result             the result of the waiting step
	 */
	public void waits(@NotNull UUID connectionUniqueId, @NotNull StepResult result) {
		if (!viewers.isOnLoadingScreen(connectionUniqueId)) return;

		Identity identity = identities.findByConnectionUniqueId(connectionUniqueId).orElse(null);
		if (identity != null && viewers.shows(connectionUniqueId) && displays(identity, result).stream().anyMatch(this::showsDialog)) return;

		viewers.handOver(connectionUniqueId);
	}

	/**
	 * Returns how Identica will show what a step waits for: a question as its presenter does, everything else as the
	 * display files say.
	 */
	private List<Display> displays(Identity identity, StepResult result) {
		Prompt prompt = result.getPrompt();
		Optional<Display> question = prompt == null ? Optional.empty() : prompts.presenters().values().stream()
				.map(presenter -> presenter.present(identity, prompt, result.getMessages()))
				.flatMap(Optional::stream)
				.findFirst();

		return question.map(List::of).orElseGet(() -> result.getMessages().stream().map(messenger::display).toList());
	}

	private boolean showsDialog(Display display) {
		return display.getParts().stream().anyMatch(part -> part instanceof DialogPart dialog && dialogs.get().containsKey(dialog.getDialog()));
	}
}
