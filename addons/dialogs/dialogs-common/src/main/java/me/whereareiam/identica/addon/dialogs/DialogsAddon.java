package me.whereareiam.identica.addon.dialogs;

import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.dialogs.condition.DialogChooser;
import me.whereareiam.identica.addon.dialogs.config.DialogsFiles;
import me.whereareiam.identica.addon.dialogs.journey.DialogsCheckpoint;
import me.whereareiam.identica.addon.dialogs.journey.HeldPlayers;
import me.whereareiam.identica.addon.dialogs.journey.JourneyListener;
import me.whereareiam.identica.addon.dialogs.platform.DialogDisplay;
import me.whereareiam.identica.addon.dialogs.platform.DialogPlatform;
import me.whereareiam.identica.addon.dialogs.presentation.DialogButtons;
import me.whereareiam.identica.addon.dialogs.presentation.DialogKind;
import me.whereareiam.identica.addon.dialogs.presentation.DialogViewers;
import me.whereareiam.identica.addon.dialogs.presentation.OpenDialogs;
import me.whereareiam.identica.addon.dialogs.presentation.QuestionPresenter;
import me.whereareiam.identica.addon.dialogs.text.GeneralDialogMessages;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.lifecycle.IdenticaShutdownEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.event.EventOrder;
import me.whereareiam.keystone.Messenger;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * Starts and stops the addon on a proxy, the same way on every platform: once Identica is ready, it reads the files and
 * texts, starts the platform and the display it picks, adds dialogs to the kinds of parts Identica shows, asks the
 * questions its dialogs name in them, registers its checkpoint for the loading screen, and registers {@link Dialogs}.
 */
public final class DialogsAddon implements EventListener {
	private static final String OWNER = "dialogs";

	private final IdenticaAPI identica;
	private final DialogsFiles files;
	private final TextService.TextSource texts;
	private final QuestionPresenter questions;
	private final DialogsCheckpoint checkpoint;
	private final JourneyListener journeys;
	private final DialogsService service;

	private DialogsAddon(IdenticaAPI identica, DialogPlatform platform, Path folder) {
		this.identica = identica;
		files = new DialogsFiles(identica.getConfigura(), folder);

		IdentityService identities = identica.getIdentityService();
		PromptService prompts = identica.getPromptService();
		Messenger<Actor, Component> messenger = identica.getTextService().messenger();
		DialogDisplay display = platform.display();
		DialogViewers viewers = new DialogViewers(platform);
		OpenDialogs open = new OpenDialogs(display);
		DialogButtons buttons = new DialogButtons(platform, viewers, open, identities, prompts, messenger);
		platform.start(buttons);
		display.start(buttons);

		// The kind comes before the addon's texts, whose display file may name it.
		messenger.parts().add(OWNER, new DialogKind(viewers, open, files::dialogs, identica.getTextService()));
		texts = identica.getTextService().add(OWNER, GeneralDialogMessages.class, folder);

		questions = new QuestionPresenter(viewers, new DialogChooser(identica.getPendingScenarioService(), files::dialogs));
		HeldPlayers held = new HeldPlayers(viewers, identities, prompts, messenger, files::dialogs);
		checkpoint = new DialogsCheckpoint(platform, held, files::loadingScreen);
		journeys = new JourneyListener(viewers, open, held);
		service = new DialogsService(files, identities, messenger);
	}

	/**
	 * Starts the addon. It stops by itself when Identica does.
	 *
	 * @param identica Identica, once it is ready
	 * @param platform the proxy's dialogs
	 * @param folder the addon's data folder
	 */
	public static void start(@NotNull IdenticaAPI identica, @NotNull DialogPlatform platform, @NotNull Path folder) {
		DialogsAddon addon = new DialogsAddon(identica, platform, folder);
		identica.getReloadables().register(addon.files);
		identica.getEventManager().register(addon.journeys);
		identica.getEventManager().register(addon.service);
		identica.getEventManager().register(addon);
		identica.getPromptService().presenters().register(addon.questions);
		identica.getCheckpoints().register(addon.checkpoint);
		Dialogs.register(addon.service);
	}

	/**
	 * Stops the addon while Identica's texts still work: its checkpoint takes no more players, Identica asks its
	 * questions in chat again, the addon no longer follows Identica's events, its files are no longer reloaded, and
	 * {@link Dialogs} is unregistered.
	 *
	 * @param event Identica stops
	 */
	@IdenticEvent(EventOrder.LOWEST)
	public void onShutdown(@NotNull IdenticaShutdownEvent event) {
		Dialogs.unregister();
		identica.getCheckpoints().unregister(checkpoint);
		identica.getPromptService().presenters().unregister(questions);
		identica.getEventManager().unregister(this);
		identica.getEventManager().unregister(service);
		identica.getEventManager().unregister(journeys);
		identica.getReloadables().unregister(files);
		texts.close();
		identica.getTextService().messenger().parts().remove(OWNER);
	}
}
