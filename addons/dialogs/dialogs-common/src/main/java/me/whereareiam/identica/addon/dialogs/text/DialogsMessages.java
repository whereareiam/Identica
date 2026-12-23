package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The words of the shipped dialogs. The files in {@code dialogs/} lay a dialog out and refer to these.
 */
@Messages("dialogs")
public interface DialogsMessages {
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

	/**
	 * Logging in with a password.
	 */
	Login login();

	/**
	 * Choosing a new password.
	 */
	Registration registration();

	/**
	 * Repeating the new password.
	 */
	Repetition repetition();

	/**
	 * Entering a two-factor code.
	 */
	Verification verification();

	/**
	 * Logging in with a password.
	 */
	interface Login {
		/**
		 * Greets the player.
		 */
		@Default("<white>Welcome back!</white>")
		Message greeting();

		/**
		 * Says what to do.
		 */
		@Default("<gray>Enter your password to continue to the server.</gray>")
		Message instruction();

		/**
		 * The button that logs in.
		 */
		@Default("<green>Log in</green>")
		Message submit();

		/**
		 * Why the player is asked again.
		 */
		Refused refused();

		/**
		 * Why the player is asked again.
		 */
		interface Refused {
			/**
			 * The password was wrong.
			 */
			@Default("<red>Wrong password. Try again.</red>")
			Message wrongPassword();

			/**
			 * Few attempts are left.
			 */
			@Default("<red>{remaining, plural, one {# try} other {# tries}} left.</red>")
			Message attemptsRemaining(int remaining);

			/**
			 * The player tried to register a name that has an account.
			 */
			@Default("<red>This name is already registered. Enter its password to log in.</red>")
			Message alreadyRegistered();
		}
	}

	/**
	 * Choosing a new password.
	 */
	interface Registration {
		/**
		 * Greets the player.
		 */
		@Default("<white>Welcome!</white>")
		Message greeting();

		/**
		 * Says what to do.
		 */
		@Default("<gray>Create a password to protect your account.</gray>")
		Message instruction();

		/**
		 * The button that takes the password.
		 */
		@Default("<green>Continue</green>")
		Message submit();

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
			 * The repeated password was another one.
			 */
			@Default("<red>The passwords did not match. Choose a password again.</red>")
			Message mismatch();

			/**
			 * The player repeated a password before choosing one.
			 */
			@Default("<red>Choose a password first.</red>")
			Message missing();
		}

		/**
		 * Which rule the password breaks.
		 */
		interface Password {
			/**
			 * The password is too short.
			 */
			@Default("<red>This password is too short.</red>")
			Message tooShort();

			/**
			 * The password is too long.
			 */
			@Default("<red>This password is too long.</red>")
			Message tooLong();

			/**
			 * The password has spaces.
			 */
			@Default("<red>A password cannot contain spaces.</red>")
			Message hasSpaces();

			/**
			 * What the password needs.
			 */
			Missing missing();

			/**
			 * What the password needs.
			 */
			interface Missing {
				/**
				 * The password needs an uppercase letter.
				 */
				@Default("<red>Add an uppercase letter.</red>")
				Message upper();

				/**
				 * The password needs a lowercase letter.
				 */
				@Default("<red>Add a lowercase letter.</red>")
				Message lower();

				/**
				 * The password needs a number.
				 */
				@Default("<red>Add a number.</red>")
				Message number();

				/**
				 * The password needs a special character.
				 */
				@Default("<red>Add a special character.</red>")
				Message special();
			}
		}
	}

	/**
	 * Repeating the new password.
	 */
	interface Repetition {
		/**
		 * Greets the player.
		 */
		@Default("<white>Almost done!</white>")
		Message greeting();

		/**
		 * Says what to do.
		 */
		@Default("<gray>Repeat your password to finish the registration.</gray>")
		Message instruction();

		/**
		 * The button that registers.
		 */
		@Default("<green>Register</green>")
		Message submit();
	}

	/**
	 * Entering a two-factor code.
	 */
	interface Verification {
		/**
		 * Greets the player.
		 */
		@Default("<white>One more step.</white>")
		Message greeting();

		/**
		 * Says what to do.
		 */
		@Default("<gray>Enter the code from your authenticator app, or a recovery code.</gray>")
		Message instruction();

		/**
		 * The label of the code field.
		 */
		@Default("<white>Code</white>")
		Message code();

		/**
		 * The button that takes the code.
		 */
		@Default("<green>Confirm</green>")
		Message submit();

		/**
		 * Why the player is asked again.
		 */
		Refused refused();

		/**
		 * Why the player is asked again.
		 */
		interface Refused {
			/**
			 * The code was wrong.
			 */
			@Default("<red>This code is not right. Try again.</red>")
			Message wrongCode();

			/**
			 * No code is expected.
			 */
			@Default("<red>There is no code to confirm right now.</red>")
			Message nothingToConfirm();
		}
	}
}
