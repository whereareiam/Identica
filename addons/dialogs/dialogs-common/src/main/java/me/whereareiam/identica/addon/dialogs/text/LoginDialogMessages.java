package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The words of the shipped {@code credential/login} dialog, for the password of an account.
 */
@Messages("dialogs.credential.login")
public interface LoginDialogMessages {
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
				"<white>Welcome back!</white>",
				"<gray>Enter your password to continue to the server.</gray>",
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
			@Default("<green>Log in</green>")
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
		 * Logging in was refused.
		 */
		Login login();

		/**
		 * Registering was refused.
		 */
		Registration registration();

		/**
		 * Moving the account was refused.
		 */
		Migration migration();

		/**
		 * Logging in was refused.
		 */
		interface Login {
			/**
			 * The password was wrong.
			 */
			@Default("<red>Wrong password. Try again.</red>")
			Message invalid();

			/**
			 * Few attempts are left.
			 */
			@Default("<red>{remaining, plural, one {# try} other {# tries}} left.</red>")
			Message attemptsRemaining(int remaining);
		}

		/**
		 * Registering was refused.
		 */
		interface Registration {
			/**
			 * The name has an account.
			 */
			@Default("<red>This name is already registered. Enter its password to log in.</red>")
			Message alreadyRegistered();
		}

		/**
		 * Moving the account was refused.
		 */
		interface Migration {
			/**
			 * The password was wrong.
			 */
			@Default("{@dialogs.credential.login.errors.login.invalid}")
			Message passwordInvalid();
		}
	}
}
