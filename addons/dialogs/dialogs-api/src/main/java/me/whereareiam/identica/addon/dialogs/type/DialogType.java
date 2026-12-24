package me.whereareiam.identica.addon.dialogs.type;

/**
 * Layout of a dialog, after the dialog types of Minecraft.
 */
public enum DialogType {
	/**
	 * A message with one button, its first.
	 */
	NOTICE,
	/**
	 * A question with two buttons, its first two. Escape presses the second.
	 */
	CONFIRMATION,
	/**
	 * Any number of buttons. A last one that closes the dialog, switches to chat or disconnects is shown below the
	 * others, and Escape presses it.
	 */
	MULTI_ACTION
}
