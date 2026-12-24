package me.whereareiam.identica.addon.dialogs;

import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The dialogs addon: the dialogs an administrator configured, and showing them to players directly.
 *
 * <p>The addon asks Identica's questions in dialogs: each dialog says which ones it asks, and the one with the most
 * matching conditions asks. A player whose client cannot show dialogs, or who switched to chat, is asked in chat. Another
 * plugin asks a question in a dialog of its own choice with {@link DialogPart#question}.</p>
 *
 * <pre>{@code
 * Dialogs.whenReady(dialogs -> dialogs.show(connectionUniqueId, "welcome", Map.of("player", name)));
 * }</pre>
 */
public interface Dialogs {
	/**
	 * Returns the running addon.
	 *
	 * @return the running addon
	 * @throws IllegalStateException when the addon is not running
	 */
	static @NotNull Dialogs get() {
		return RunningDialogs.get();
	}

	/**
	 * Returns the running addon, or empty when it is not running.
	 *
	 * @return the running addon, if any
	 */
	static @NotNull Optional<Dialogs> find() {
		return RunningDialogs.find();
	}

	/**
	 * Runs the action once the addon is running, with its dialogs loaded. When it already is, the action
	 * runs immediately; otherwise it runs once, on the thread that starts the addon.
	 *
	 * @param action action to run with the addon
	 */
	static void whenReady(@NotNull Consumer<Dialogs> action) {
		RunningDialogs.whenReady(action);
	}

	/**
	 * Registers the running addon and runs the actions waiting in {@link #whenReady(Consumer)}. Called by the addon
	 * when it starts; other plugins never call it.
	 *
	 * @param dialogs the running addon
	 * @throws IllegalStateException when an addon is already registered
	 */
	@ApiStatus.Internal
	static void register(@NotNull Dialogs dialogs) {
		RunningDialogs.register(dialogs);
	}

	/**
	 * Removes the running addon. Called by the addon when it stops; other plugins never call it.
	 */
	@ApiStatus.Internal
	static void unregister() {
		RunningDialogs.unregister();
	}

	/**
	 * Finds a configured dialog.
	 *
	 * @param id the dialog's ID, the path of its file below {@code dialogs/} without the extension, such as
	 *           {@code credential/login}
	 * @return the dialog, or empty when none has that ID
	 */
	@NotNull Optional<Dialog> dialog(@NotNull String id);

	/**
	 * Shows a configured dialog to a player. A player whose client cannot show dialogs, or who switched to chat,
	 * is not shown it.
	 *
	 * @param connectionUniqueId the unique id of the player's connection on the proxy
	 * @param dialogId the dialog's ID
	 * @param placeholders values for the dialog's {@code {placeholders}}, shown as they are and never read as markup
	 * @throws IllegalArgumentException when no dialog has that ID
	 */
	void show(@NotNull UUID connectionUniqueId, @NotNull String dialogId, @NotNull Map<String, String> placeholders);

	/**
	 * Closes the dialog the addon showed a player, if any.
	 *
	 * @param connectionUniqueId the unique id of the player's connection on the proxy
	 */
	void clear(@NotNull UUID connectionUniqueId);
}
