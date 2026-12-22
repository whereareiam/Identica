package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why a player cannot join under a username.
 */
@Messages("account.username")
public interface UsernameMessages {
	/**
	 * Another connection is logging in under the username.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>This name is being logged in from another location.</white>",
			"<white>Try again shortly.</white>",
			"",
			"{@general.footer}"
	})
	Message held();

	/**
	 * Another account keeps the username.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>The username <green>{username}</green> is already taken.</white>",
			"<white>Please join with another username.</white>",
			"",
			"{@general.footer}"
	})
	Message taken(String username);

	/**
	 * The player held a username whose owner joined, and gets another one.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>The owner of the username <green>{username}</green> has joined.</white>",
			"<white>Join again to play as <green>{renamed}</green>.</white>",
			"",
			"{@general.footer}"
	})
	Message holderReplaced(String username, String renamed);

	/**
	 * The username could not be looked up.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Unable to prepare your username.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message prepareFailed();

	/**
	 * The provider's username could not be taken over.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Unable to synchronize username.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message synchronizationFailed();

	/**
	 * The username could not be saved.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Unable to persist username changes.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message persistenceFailed();
}
