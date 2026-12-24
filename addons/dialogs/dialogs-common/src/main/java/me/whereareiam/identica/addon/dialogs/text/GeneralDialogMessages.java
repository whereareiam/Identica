package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Words the dialogs share.
 */
@Messages("dialogs.general")
public interface GeneralDialogMessages {
	/**
	 * The button that leaves the server.
	 */
	@Default("<white>Leave</white>")
	Message leave();

	/**
	 * The screen of a player who pressed it.
	 */
	@Default("<white>You left the server.</white>")
	Message left();

	/**
	 * The label of a password field.
	 */
	@Default("<white>Password</white>")
	Message password();
}
