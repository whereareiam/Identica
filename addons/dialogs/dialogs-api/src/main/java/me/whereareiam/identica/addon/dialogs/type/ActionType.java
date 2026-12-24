package me.whereareiam.identica.addon.dialogs.type;

/**
 * What a dialog button does.
 */
public enum ActionType {
	/**
	 * Runs its command as the player, with each {@code $(key)} replaced by the value of that field.
	 */
	COMMAND,
	/**
	 * Answers what Identica's message asks for, with the fields named like those of its prompt, such as
	 * {@code password}: Identica builds the command line from its configured commands, so a renamed command keeps
	 * working.
	 */
	ANSWER,
	/**
	 * Asks the player to open its URL.
	 */
	URL,
	/**
	 * Copies its text to the clipboard.
	 */
	COPY,
	/**
	 * Only closes the dialog.
	 */
	CLOSE,
	/**
	 * Closes the dialog and switches the player to chat: the addon shows them no more dialogs until they reconnect,
	 * and they answer Identica's chat prompts.
	 */
	CHAT,
	/**
	 * Disconnects the player from the proxy, with its text as the reason their client shows.
	 */
	DISCONNECT;

	/**
	 * Tells whether the button leads away from the dialog instead of doing something with it, as closing it, switching
	 * to chat and leaving the server do.
	 *
	 * @return whether it leads away
	 */
	public boolean isLeaving() {
		return this == CLOSE || this == CHAT || this == DISCONNECT;
	}
}
