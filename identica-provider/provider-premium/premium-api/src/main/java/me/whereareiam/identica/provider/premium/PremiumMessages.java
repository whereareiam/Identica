package me.whereareiam.identica.provider.premium;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Premium's texts.
 */
@Messages("premium")
public interface PremiumMessages {
	/**
	 * What the provider does, where the player picks how to register, log in or migrate.
	 */
	@Default("Use Minecraft account for registration.")
	Message description();

	/**
	 * Disconnects the player, who rejoins so their premium login can be checked.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Please rejoin to verify your premium account.",
			"",
			"<gray>If you don't have a premium account, you'll be",
			"<gray>asked to choose a different provider next time.",
			"",
			"{@messages.footer}"
	})
	Message rejoin();

	/**
	 * Refuses a client that joined with the username of a linked premium account without being logged in to it.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>This username belongs to a premium account.",
			"",
			"<gray>Log in with that Minecraft account,",
			"<gray>or join with a different username.",
			"",
			"{@messages.footer}"
	})
	Message ownedUsername();

	/**
	 * Confirming a login with a second factor.
	 */
	Verification verification();

	/**
	 * The answers to {@code /premium}.
	 */
	Move move();

	/**
	 * What a player is told once they are in.
	 */
	Completion completion();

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
	 * The answers to {@code /premium}.
	 */
	interface Move {
		/**
		 * Asks the player to confirm the move.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				"  <white>You are about to switch to a <gold>licensed Minecraft account</gold>.</white>",
				"  <white>After this, you will log in with that licensed account.</white>",
				" ",
				"  <yellow>/premium confirm</yellow> <dark_gray>- <white>Continue migration</white>",
				"  <yellow>/premium cancel</yellow> <dark_gray>- <white>Cancel migration</white>",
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
				"<white>migration to the premium provider.</white>",
				"",
				"{@messages.footer}"
		})
		Message confirmed();

		/**
		 * The move needs a verified code first.
		 */
		@Default("{@messages.prefix}<white>Confirm your verification code with <yellow>/premium confirm</yellow> <gray>[Code]</gray> before starting premium migration.</white>")
		Message verificationRequired();

		/**
		 * The move was cancelled.
		 */
		@Default("{@messages.prefix}<white>Premium migration cancelled.</white>")
		Message cancelled();

		/**
		 * The move waited too long.
		 */
		@Default("{@messages.prefix}<white>Premium migration request expired.</white>")
		Message expired();

		/**
		 * No move waits to be confirmed.
		 */
		@Default("{@messages.prefix}<white>No pending premium migration.</white>")
		Message noPending();

		/**
		 * A move already waits.
		 */
		@Default("{@messages.prefix}<white>Premium migration already pending.</white>")
		Message pendingExists();

		/**
		 * The account already uses the provider.
		 */
		@Default("{@messages.prefix}<white>Premium is already your primary provider.</white>")
		Message alreadyPrimary();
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
				"  <white>Your existing <gold>premium session</gold> was reused.</white>",
				" ",
				"  <gray>No new verification was required.</gray>",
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
		@Default("<dark_gray>Your premium session was reused.</dark_gray>")
		Message recognitionSubtitle();

		/**
		 * The player logged in.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Welcome back, <green>{player}</green>.</white>",
				"  <white>You were authenticated <gold>via premium provider</gold>.</white>",
				" ",
				"  <gray>Enjoy your session.</gray>",
				" "
		})
		Message authentication(String player);

		/**
		 * Title above {@link #authentication}, shown by {@code display.yml}.
		 */
		@Default("<gold><bold>Verified</bold></gold>")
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
				"  <white>Your account was registered <gold>via premium provider</gold>.</white>",
				" ",
				"  <gray>Your premium account will be used for future logins.</gray>",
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
		@Default("<dark_gray>Your premium account is ready.</dark_gray>")
		Message registrationSubtitle();

		/**
		 * The account moved to Premium.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Premium provider migration <green>completed</green>.</white>",
				"  <white>Your account now authenticates <gold>via premium provider</gold>.</white>",
				" ",
				"  <gray>Rejoin with your licensed Minecraft account from now on.</gray>",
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
		@Default("<dark_gray>Premium migration completed.</dark_gray>")
		Message migrationSubtitle();
	}
}
