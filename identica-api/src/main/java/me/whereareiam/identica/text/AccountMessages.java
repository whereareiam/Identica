package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What a player is told about their account.
 */
@Messages("account.account")
public interface AccountMessages {
	/**
	 * A registration found an account for the same identity.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>An account for this identity already exists.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message alreadyExists();

	/**
	 * An administrator cleared data of the account.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Your session has been cleared.</white>",
			"<white>Please rejoin to continue.</white>",
			"",
			"{@general.footer}"
	})
	Message cleared();

	/**
	 * An administrator deleted the account.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Your account has been deleted.</white>",
			"<white>Please rejoin to continue.</white>",
			"",
			"{@general.footer}"
	})
	Message deleted();
}
