package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.DialogAction;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.platform.DialogPlatform;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

/**
 * Acts on the buttons of the dialog a player has open: an answer button answers what the dialog asks for, a command
 * button runs its command as the player, a disconnect button disconnects the player, and the chat button switches them
 * to chat. Only the buttons of the open dialog act, so a client cannot make the proxy run any other command.
 */
@RequiredArgsConstructor
public final class DialogButtons implements DialogPlatform.Listener {
	private final DialogPlatform platform;
	private final DialogViewers viewers;
	private final OpenDialogs open;
	private final IdentityService identities;
	private final PromptService prompts;
	private final Messenger<Actor, Component> messenger;

	@Override
	public void clicked(@NotNull UUID connectionUniqueId, @NotNull String click, @NotNull Map<String, String> values) {
		if (DialogClicks.CHAT.equals(click)) {
			switchToChat(connectionUniqueId);
			return;
		}

		OpenDialogs.Opened opened = open.find(connectionUniqueId).orElse(null);
		if (opened == null || !opened.getDialog().getId().equals(values.get(DialogClicks.DIALOG))) return;

		DialogAction action = DialogClicks.action(opened.getDialog(), values.get(DialogClicks.BUTTON));
		if (action == null) return;

		if (DialogClicks.DISCONNECT.equals(click) && action.getType() == ActionType.DISCONNECT) {
			platform.disconnect(connectionUniqueId, opened.getText().render(action.getValue()));
			return;
		}
		if (!DialogClicks.COMMAND.equals(click)) return;

		String command = command(opened.getPart(), action, values);
		if (command != null) run(connectionUniqueId, command);
	}

	@Override
	public void left(@NotNull UUID connectionUniqueId) {
		viewers.forget(connectionUniqueId);
		open.forget(connectionUniqueId);
	}

	/**
	 * Builds the command a button runs: an answer button's from what the dialog asks for, a command button's from its
	 * template.
	 */
	private @Nullable String command(DialogPart part, DialogAction action, Map<String, String> values) {
		if (action.getType() == ActionType.COMMAND) return DialogClicks.fill(action.getValue(), values);
		if (action.getType() != ActionType.ANSWER || part.getPrompt() == null) return null;

		return prompts.answer(part.getPrompt(), values).orElse(null);
	}

	private void run(UUID connectionUniqueId, String command) {
		CheckpointStop stop = viewers.stop(connectionUniqueId).orElse(null);
		if (stop == null) {
			platform.run(connectionUniqueId, command);
			return;
		}

		stop.answer(command);
	}

	/**
	 * Switches a player to chat and tells them there what their dialog said, so they know what to answer. A player held
	 * on the loading screen goes on to the step's server for it, since the loading screen shows no chat.
	 */
	private void switchToChat(UUID connectionUniqueId) {
		viewers.switchToChat(connectionUniqueId);
		OpenDialogs.Opened opened = open.find(connectionUniqueId).orElse(null);
		if (opened != null) open.close(connectionUniqueId, opened);

		viewers.handOver(connectionUniqueId);
		if (opened == null || opened.getPart().getMessages().isEmpty()) return;

		identities.findByConnectionUniqueId(connectionUniqueId).ifPresent(identity -> tell(identity, opened));
	}

	private void tell(Identity identity, OpenDialogs.Opened opened) {
		DialogPart part = opened.getPart();
		if (part.getPrompt() != null) {
			prompts.open(identity, part.getPrompt(), part.getMessages());
			return;
		}

		Component text = opened.getText().render(part.getText().getSource());
		messenger.send(identity, Display.chat(Content.of("{text}")).with("text", messenger.value(text)));
	}
}
