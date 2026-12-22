package me.whereareiam.identica.provider.credential;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Credential's texts. Its steps ask with {@link CredentialPrompts}.
 */
@Messages("credential")
public interface CredentialMessages {
	/**
	 * What the provider does, where the player picks how to register, log in or migrate.
	 */
	@Default("Register using password.")
	Message description();

	/**
	 * Logging in with a password.
	 */
	Login login();

	/**
	 * Confirming a login with a second factor.
	 */
	Verification verification();

	/**
	 * Creating a password account.
	 */
	Registration registration();

	/**
	 * Moving an account to Credential.
	 */
	Migration migration();

	/**
	 * The answers to {@code /credential}.
	 */
	Move move();

	/**
	 * The rule a new password breaks.
	 */
	Password password();

	/**
	 * The answers to {@code /changepassword}.
	 */
	PasswordChange passwordChange();

	/**
	 * What a player is told once they are in.
	 */
	Completion completion();

	/**
	 * The answers to {@code /identica credential}.
	 */
	Admin admin();

	/**
	 * Logging in with a password.
	 */
	interface Login {
		/**
		 * Asks for the password.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Welcome back to our server.</white>",
				"  <white>Please log in to proceed.</white>",
				" ",
				"  <white>Use <yellow>/login</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message prompt();

		/**
		 * The password is wrong.
		 */
		@Default("{@messages.prefix}<white>Invalid <red>password</red>.</white>")
		Message invalid();

		/**
		 * The username has no password account.
		 */
		@Default("{@messages.prefix}<white>No password account found.</white>")
		Message notRegistered();

		/**
		 * No login waits for a password.
		 */
		@Default("{@messages.prefix}<white>No pending login.</white>")
		Message noPending();

		/**
		 * Refuses the player after too many wrong passwords.
		 */
		@Default({
				"{@messages.header}",
				"",
				"<white>Too many attempts.</white>",
				"<white>Try again in <red>{seconds}s</red>.</white>",
				"",
				"{@messages.footer}"
		})
		Message attemptsExceeded(long seconds);

		/**
		 * Warns the player who has few attempts left.
		 */
		@Default("{@messages.prefix}<white>You have <red>{remaining}</red> tries left.</white>")
		Message attemptsRemaining(int remaining);
	}

	/**
	 * Confirming a login with a second factor.
	 */
	interface Verification {
		/**
		 * Asks for the code of the account's authenticator app.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Verification required for your account.</white>",
				"  <white>Use <yellow>/2fa confirm</yellow> <gray>[Code]</gray> to continue.</white>",
				" "
		})
		Message code();

		/**
		 * The account needs a verified code before the login completes, but has no method to give one.
		 */
		@Default("{@messages.prefix}<white>A verification method is <red>required</red> before login.</white>")
		Message required();

		/**
		 * The account's method cannot be used right now.
		 */
		@Default("{@messages.prefix}<white>Your selected verification method is <red>unavailable</red>.</white>")
		Message unavailable();
	}

	/**
	 * Creating a password account.
	 */
	interface Registration {
		/**
		 * Asks for a new password.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>To create your password account, you have to</white>",
				"  <white>walk through some registration steps.</white>",
				" ",
				"  <gray>Information:</gray>",
				"   <gray>6-32 characters, at least 1 uppercase, 1 lowercase,</gray>",
				"   <gray>1 number, and 1 special character.</gray>",
				" ",
				"  <white>Use <yellow>/pass</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message prompt();

		/**
		 * Asks for the new password again.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>To finish your password account registration,</white>",
				"  <white>repeat the same password you entered before.</white>",
				" ",
				"  <white>Use <yellow>/passconfirm</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message repeatPrompt();

		/**
		 * Admins turned registration off.
		 */
		@Default("{@messages.prefix}<white>Registration is <red>disabled</red>.</white>")
		Message disabled();

		/**
		 * The username has a password account already; asks to log in to it.
		 */
		@Default("{@messages.prefix}<white>Your account is already <green>registered</green>.</white>")
		Message alreadyRegistered();

		/**
		 * The repeated password differs.
		 */
		@Default("{@messages.prefix}<white>Passwords do not <red>match</red>.</white>")
		Message mismatch();

		/**
		 * No registration waits for a password to repeat.
		 */
		@Default("{@messages.prefix}<white>No pending registration.</white>")
		Message noPending();
	}

	/**
	 * Moving an account to Credential.
	 */
	interface Migration {
		/**
		 * Asks for the password the account already has.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>To migrate this account to the <gold>credential provider</gold>,</white>",
				"  <white>first verify your current password.</white>",
				" ",
				"  <white>Use <yellow>/login</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message passwordPrompt();

		/**
		 * The password the account already has is wrong.
		 */
		@Default("{@messages.prefix}<white>Your current password is <red>invalid</red>.</white>")
		Message passwordInvalid();

		/**
		 * Asks for a new password.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Your account is moving to the credential provider.</white>",
				"  <white>Choose the password you want to sign in with from now on.</white>",
				" ",
				"  <gray>Information:</gray>",
				"   <gray>6-32 characters, at least 1 uppercase, 1 lowercase,</gray>",
				"   <gray>1 number, and 1 special character.</gray>",
				" ",
				"  <white>Use <yellow>/pass</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message prompt();

		/**
		 * Asks for the new password again.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Repeat the same password to finish your</white>",
				"  <white>migration to the credential provider.</white>",
				" ",
				"  <white>Use <yellow>/passconfirm</yellow> <gray>[Password]</gray> to continue.</white>",
				" "
		})
		Message repeatPrompt();

		/**
		 * Admins turned new passwords off.
		 */
		@Default("{@messages.prefix}<white>Credential migration is <red>disabled</red>.</white>")
		Message disabled();

		/**
		 * The repeated password differs.
		 */
		@Default("{@messages.prefix}<white>Migration passwords do not <red>match</red>.</white>")
		Message mismatch();

		/**
		 * No migration waits for a password to repeat.
		 */
		@Default("{@messages.prefix}<white>No pending credential migration password step.</white>")
		Message noPending();
	}

	/**
	 * The answers to {@code /credential}.
	 */
	interface Move {
		/**
		 * Asks the player to confirm the move.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				"  <white>You are about to migrate to the <gold>credential provider</gold>.</white>",
				"  <white>After this, this account will authenticate through credentials.</white>",
				" ",
				"  <yellow>/credential confirm</yellow> <dark_gray>- <white>Continue migration</white>",
				"  <yellow>/credential cancel</yellow> <dark_gray>- <white>Cancel migration</white>",
				" "
		})
		Message confirm();

		/**
		 * Disconnects the player, who confirmed the move and rejoins to complete it.
		 */
		@Default({
				"{@messages.header}",
				"",
				"<white>Please rejoin the server to proceed with</white>",
				"<white>migration to the credential provider.</white>",
				"",
				"{@messages.footer}"
		})
		Message confirmed();

		/**
		 * The move needs a verified code first.
		 */
		@Default("{@messages.prefix}<white>Confirm your verification code with <yellow>/credential confirm</yellow> <gray>[Code]</gray> before starting credential migration.</white>")
		Message verificationRequired();

		/**
		 * The move was cancelled.
		 */
		@Default("{@messages.prefix}<white>Credential migration cancelled.</white>")
		Message cancelled();

		/**
		 * The move waited too long.
		 */
		@Default("{@messages.prefix}<white>Credential migration request expired.</white>")
		Message expired();

		/**
		 * No move waits to be confirmed.
		 */
		@Default("{@messages.prefix}<white>No pending credential migration.</white>")
		Message noPending();

		/**
		 * A move already waits.
		 */
		@Default("{@messages.prefix}<white>Credential migration already pending.</white>")
		Message pendingExists();

		/**
		 * The account already uses the provider.
		 */
		@Default("{@messages.prefix}<white>Credential is already your primary provider.</white>")
		Message alreadyPrimary();
	}

	/**
	 * The rule a new password breaks.
	 */
	interface Password {
		/**
		 * It is too short.
		 */
		@Default("{@messages.prefix}<white>Credential is too <red>short</red>.</white>")
		Message tooShort();

		/**
		 * It is too long.
		 */
		@Default("{@messages.prefix}<white>Credential is too <red>long</red>.</white>")
		Message tooLong();

		/**
		 * It has spaces.
		 */
		@Default("{@messages.prefix}<white>Credential cannot contain <red>spaces</red>.</white>")
		Message hasSpaces();

		/**
		 * It has too few uppercase letters.
		 */
		@Default("{@messages.prefix}<white>Credential needs an <red>uppercase</red> letter.</white>")
		Message missingUpper();

		/**
		 * It has too few lowercase letters.
		 */
		@Default("{@messages.prefix}<white>Credential needs a <red>lowercase</red> letter.</white>")
		Message missingLower();

		/**
		 * It has too few numbers.
		 */
		@Default("{@messages.prefix}<white>Credential needs a <red>number</red>.</white>")
		Message missingNumber();

		/**
		 * It has too few special characters.
		 */
		@Default("{@messages.prefix}<white>Credential needs a <red>special</red> character.</white>")
		Message missingSpecial();
	}

	/**
	 * The answers to {@code /changepassword}.
	 */
	interface PasswordChange {
		/**
		 * The password was changed.
		 */
		@Default("{@messages.prefix}<white>Credential <green>updated</green>.</white>")
		Message changed();

		/**
		 * The repeated password differs.
		 */
		@Default("{@messages.prefix}<white>Passwords do not <red>match</red>.</white>")
		Message mismatch();

		/**
		 * The current password is wrong.
		 */
		@Default("{@messages.prefix}<white>Current password is <red>invalid</red>.</white>")
		Message invalidCurrent();

		/**
		 * The player is not logged in.
		 */
		@Default("{@messages.prefix}<white>You must be <red>logged in</red> to change password.</white>")
		Message notLoggedIn();
	}

	/**
	 * What a player is told once they are in.
	 */
	interface Completion {
		/**
		 * A returning player was recognised.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Welcome back, <green>{player}</green>.</white>",
				"  <white>Your existing <gold>session</gold> was reused.</white>",
				" ",
				"  <gray>Enjoy your stay.</gray>",
				" "
		})
		Message recognition(String player);

		/**
		 * Title above {@link #recognition}, shown by {@code display.yml}.
		 */
		@Default("<gold><bold>Session Restored</bold></gold>")
		Message recognitionTitle();

		/**
		 * Line below {@link #recognitionTitle}.
		 */
		@Default("<dark_gray>Your session was reused.</dark_gray>")
		Message recognitionSubtitle();

		/**
		 * The player logged in.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Welcome back, <green>{player}</green>.</white>",
				"  <white>You were authenticated <gold>via password</gold>.</white>",
				" ",
				"  <gray>Enjoy your stay.</gray>",
				" "
		})
		Message authentication(String player);

		/**
		 * Title above {@link #authentication}, shown by {@code display.yml}.
		 */
		@Default("<gold><bold>Signed In</bold></gold>")
		Message authenticationTitle();

		/**
		 * Line below {@link #authenticationTitle}.
		 */
		@Default("<dark_gray>You were authenticated.</dark_gray>")
		Message authenticationSubtitle();

		/**
		 * The player registered.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Welcome, <green>{player}</green>.</white>",
				"  <white>You just registered <gold>via credential provider</gold>.</white>",
				"  <white>Please take a moment to read the server rules.</white>",
				" ",
				"  <gray>We hope you enjoy your stay.</gray>",
				" "
		})
		Message registration(String player);

		/**
		 * Title above {@link #registration}, shown by {@code display.yml}.
		 */
		@Default("<gold><bold>Registered</bold></gold>")
		Message registrationTitle();

		/**
		 * Line below {@link #registrationTitle}.
		 */
		@Default("<dark_gray>You were registered.</dark_gray>")
		Message registrationSubtitle();

		/**
		 * The account moved to Credential.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Credential provider migration <green>completed</green>.</white>",
				"  <white>Your account now authenticates <gold>via credential provider</gold>.</white>",
				" ",
				"  <gray>Use credential login from now on.</gray>",
				" "
		})
		Message migration();

		/**
		 * Title above {@link #migration}, shown by {@code display.yml}.
		 */
		@Default("<gold><bold>Migrated</bold></gold>")
		Message migrationTitle();

		/**
		 * Line below {@link #migrationTitle}.
		 */
		@Default("<dark_gray>Credential migration completed.</dark_gray>")
		Message migrationSubtitle();
	}

	/**
	 * The answers to {@code /identica credential}.
	 */
	interface Admin {
		/**
		 * The account was registered.
		 */
		@Default("{@messages.prefix}<white>Credential account <green>registered</green>.</white>")
		Message registered();

		/**
		 * The password was set.
		 */
		@Default("{@messages.prefix}<white>Credential <green>updated</green>.</white>")
		Message passwordSet();

		/**
		 * No password account has the username.
		 */
		@Default("{@messages.prefix}<white>No password account found.</white>")
		Message notFound();

		/**
		 * The username has a password account already.
		 */
		@Default("{@messages.prefix}<white>Credential account already <green>registered</green>.</white>")
		Message alreadyRegistered();

		/**
		 * An account holds the username already.
		 */
		@Default("{@messages.prefix}<white>Account <gray>{username}</gray> [<gray>{uniqueId}</gray>] holds <gray>{target}</gray> already, so nothing was registered.</white>")
		Message accountExists(String target, String username, String uniqueId);

		/**
		 * The UUID reserved for the username belongs to another account.
		 */
		@Default("{@messages.prefix}<white>The UUID <gray>{uniqueId}</gray> reserved for <gray>{target}</gray> belongs to account <gray>{username}</gray> already, so nothing was registered.</white>")
		Message reservationTaken(String target, String username, String uniqueId);
	}
}
