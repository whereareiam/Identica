package me.whereareiam.identica.addon.dialogs;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.config.DialogsFiles;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The running addon behind {@link Dialogs}: the files' dialogs and rules, and the dialogs other plugins show directly.
 */
@RequiredArgsConstructor
final class DialogsService implements Dialogs, EventListener {
	private final DialogsFiles files;
	private final IdentityService identities;
	private final Messenger<Actor, Component> messenger;
	private final Map<UUID, Showing> shown = new ConcurrentHashMap<>();

	@Override
	public @NotNull Optional<Dialog> dialog(@NotNull String id) {
		return Optional.ofNullable(files.dialogs().get(id));
	}

	@Override
	public @NotNull List<DialogRule> rules() {
		return files.rules();
	}

	@Override
	public void show(@NotNull UUID connectionUniqueId, @NotNull String dialogId, @NotNull Map<String, String> placeholders) {
		if (!files.dialogs().containsKey(dialogId)) throw new IllegalArgumentException("No dialog has the ID " + dialogId);

		Map<String, Value> values = new HashMap<>();
		placeholders.forEach((name, value) -> values.put(name, Value.text(value)));
		identities.findByConnectionUniqueId(connectionUniqueId).ifPresent(identity -> {
			Showing previous = shown.put(connectionUniqueId, messenger.send(identity, Display.of(DialogPart.of(dialogId)).with(values)));
			if (previous != null) previous.close();
		});
	}

	@Override
	public void clear(@NotNull UUID connectionUniqueId) {
		Showing showing = shown.remove(connectionUniqueId);
		if (showing != null) showing.close();
	}

	/**
	 * Forgets a player who left.
	 *
	 * @param event the player left
	 */
	@IdenticEvent
	public void onIdentityDetached(@NotNull IdentityDetachedEvent event) {
		shown.remove(event.getUniqueId());
	}
}
