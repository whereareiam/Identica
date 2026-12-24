package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The words of the shipped {@code verification} dialog, for a two-factor code.
 */
@Messages("dialogs.verification")
public interface VerificationDialogMessages {
	/**
	 * What the player sees.
	 */
	Window window();

	/**
	 * Why the player is asked again.
	 */
	Errors errors();

	/**
	 * What the player sees.
	 */
	interface Window {
		/**
		 * The lines above the fields; {@code error} is why the player is asked again.
		 */
		@Default({
				"<white>One more step.</white>",
				"<gray>Enter the code from your authenticator app, or a recovery code.</gray>",
				"{error}"
		})
		Message body(Message error);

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
			 * The code.
			 */
			@Default("<white>Code</white>")
			Message code();
		}

		/**
		 * The labels of its buttons.
		 */
		interface Buttons {
			/**
			 * Sends the answer.
			 */
			@Default("<green>Confirm</green>")
			Message submit();

			/**
			 * Leaves the server.
			 */
			@Default("{@dialogs.general.leave}")
			Message leave();
		}
	}

	/**
	 * Why the player is asked again.
	 */
	interface Errors {
		/**
		 * The code was refused.
		 */
		Code code();

		/**
		 * The code was refused.
		 */
		interface Code {
			/**
			 * It was wrong.
			 */
			@Default("<red>This code is not right. Try again.</red>")
			Message invalidCode();

			/**
			 * No code is expected.
			 */
			@Default("<red>There is no code to confirm right now.</red>")
			Message noPending();
		}
	}
}
