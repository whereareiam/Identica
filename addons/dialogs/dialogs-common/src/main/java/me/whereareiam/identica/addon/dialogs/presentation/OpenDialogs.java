package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.platform.DialogDisplay;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.logging.Logger;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The dialog each player has open. A player keeps it until what showed it is taken down, another dialog replaces it,
 * or they switch to chat or leave.
 */
@RequiredArgsConstructor
public final class OpenDialogs {
	private final DialogDisplay display;
	private final Map<UUID, Opened> open = new ConcurrentHashMap<>();

	/**
	 * Opens a dialog, which replaces the one the player has open.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param dialog             the dialog
	 * @param part               what is shown with it
	 * @param text               words the dialog's texts for the player
	 * @return the open dialog, to {@link #close} once what showed it is taken down
	 */
	@NotNull Opened open(@NotNull UUID connectionUniqueId, @NotNull Dialog dialog, @NotNull DialogPart part, @NotNull DialogText text) {
		Opened opened = new Opened(dialog, part, text);
		open.put(connectionUniqueId, opened);
		Logger.debug("Dialog shown connection=%s dialog=%s", connectionUniqueId, dialog.getId());
		display.show(connectionUniqueId, dialog, text);

		return opened;
	}

	/**
	 * Closes a dialog, unless the player has another one open by now.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param opened             the dialog to close
	 */
	void close(@NotNull UUID connectionUniqueId, @NotNull Opened opened) {
		if (!open.remove(connectionUniqueId, opened)) return;

		Logger.debug("Dialog closed connection=%s dialog=%s", connectionUniqueId, opened.getDialog().getId());
		display.clear(connectionUniqueId);
	}

	@NotNull Optional<Opened> find(@NotNull UUID connectionUniqueId) {
		return Optional.ofNullable(open.get(connectionUniqueId));
	}

	/**
	 * Shows a player the dialog they have open once more, since a client closes its dialog when it changes servers.
	 *
	 * @param connectionUniqueId the player's connection
	 */
	public void showAgain(@NotNull UUID connectionUniqueId) {
		Opened opened = open.get(connectionUniqueId);
		if (opened == null) return;

		Logger.debug("Dialog shown again connection=%s dialog=%s", connectionUniqueId, opened.getDialog().getId());
		display.show(connectionUniqueId, opened.getDialog(), opened.getText());
	}

	void forget(@NotNull UUID connectionUniqueId) {
		open.remove(connectionUniqueId);
	}

	/**
	 * A dialog a player has open. Each one is its own: the same dialog shown again is a new one, so closing the earlier
	 * one leaves it open.
	 */
	@Getter(AccessLevel.PACKAGE)
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	static final class Opened {
		private final @NotNull Dialog dialog;
		private final @NotNull DialogPart part;
		private final @NotNull DialogText text;
	}
}
