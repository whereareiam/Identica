package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The words of the shipped {@code credential/repeat-password} dialog, for the new password once more.
 */
@Messages("dialogs.credential.repeat-password")
public interface RepeatPasswordDialogMessages {
	/**
	 * What the player sees.
	 */
	Window window();

	/**
	 * What the player sees.
	 */
	interface Window {
		/**
		 * The lines above the fields.
		 */
		@Default({
				"<white>Almost done!</white>",
				"<gray>Repeat your password to finish the registration.</gray>"
		})
		Message body();

		/**
		 * The labels of its fields.
		 */
		Fields fields();

		/**
		 * The labels of its buttons.
		 */
		Buttons buttons();

		/**
		 * The labels of its fields.
		 */
		interface Fields {
			/**
			 * The password.
			 */
			@Default("{@dialogs.general.password}")
			Message password();
		}

		/**
		 * The labels of its buttons.
		 */
		interface Buttons {
			/**
			 * Sends the answer.
			 */
			@Default("<green>Register</green>")
			Message submit();

			/**
			 * Leaves the server.
			 */
			@Default("{@dialogs.general.leave}")
			Message leave();
		}
	}
}
