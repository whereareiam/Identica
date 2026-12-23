package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The words of the shipped {@code credential/register} dialog, for a new password.
 */
@Messages("dialogs.credential.register")
public interface RegisterDialogMessages {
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
				"<white>Welcome!</white>",
				"<gray>Create a password to protect your account.</gray>",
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
			@Default("<green>Continue</green>")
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
		 * Why the repeated password did not count.
		 */
		Repeat repeat();

		/**
		 * Which rule the password breaks.
		 */
		Password password();

		/**
		 * Why the repeated password did not count.
		 */
		interface Repeat {
			/**
			 * It was another one.
			 */
			@Default("<red>The passwords did not match. Choose a password again.</red>")
			Message mismatch();

			/**
			 * The player repeated a password before choosing one.
			 */
			@Default("<red>Choose a password first.</red>")
			Message noPending();
		}

		/**
		 * Which rule the password breaks.
		 */
		interface Password {
			/**
			 * It is too short.
			 */
			@Default("<red>This password is too short.</red>")
			Message tooShort();

			/**
			 * It is too long.
			 */
			@Default("<red>This password is too long.</red>")
			Message tooLong();

			/**
			 * It has spaces.
			 */
			@Default("<red>A password cannot contain spaces.</red>")
			Message hasSpaces();

			/**
			 * It lacks a kind of character.
			 */
			Missing missing();

			/**
			 * It lacks a kind of character.
			 */
			interface Missing {
				/**
				 * It needs an uppercase letter.
				 */
				@Default("<red>Add an uppercase letter.</red>")
				Message upper();

				/**
				 * It needs a lowercase letter.
				 */
				@Default("<red>Add a lowercase letter.</red>")
				Message lower();

				/**
				 * It needs a number.
				 */
				@Default("<red>Add a number.</red>")
				Message number();

				/**
				 * It needs a special character.
				 */
				@Default("<red>Add a special character.</red>")
				Message special();
			}
		}
	}
}
