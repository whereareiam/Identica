package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What a player is told about their session.
 */
@Messages("sessions")
public interface SessionMessages {
	/**
	 * The player is disconnected, because the account logged in elsewhere.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Your session was interrupted.</white>",
			"<white>Logged in from another location.</white>",
			"",
			"{@messages.footer}"
	})
	Message concurrentLogin();

	/**
	 * The login is refused, because the account is logged in elsewhere.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>This account is already logged in.</white>",
			"<white>Log out from the other location first.</white>",
			"",
			"{@messages.footer}"
	})
	Message concurrentLoginRefused();

	/**
	 * The player is disconnected, because their account changed while they logged in.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Reconnect to try again.</white>",
			"",
			"{@messages.footer}"
	})
	Message concurrentChange();

	/**
	 * The session of an authenticated player could not be created.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to establish your session.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message buildFailed();

	/**
	 * An administrator ended the session.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Your session was ended.</white>",
			"<white>Please rejoin to continue.</white>",
			"",
			"{@messages.footer}"
	})
	Message ended();

	/**
	 * A command needs a session the player does not have.
	 */
	@Default("{@messages.prefix}<white>You must have an <red>active session</red> to use this command.</white>")
	Message required();

	/**
	 * A command that belongs to a player's own account was run by the console.
	 */
	@Default("{@messages.prefix}<white>This command can only be used by a player.</white>")
	Message playerOnly();
}
