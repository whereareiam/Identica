package me.whereareiam.identica.feature.sentinel;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why a sentinel refused a connection.
 */
@Messages("feature.sentinel")
public interface SentinelMessages {
	/**
	 * The connection resumed its login too often.
	 *
	 * @param seconds how long the lockout lasts
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Too many resume attempts.</white>",
			"<white>Please try again in <green>{seconds}s</green>.</white>",
			"",
			"{@general.footer}"
	})
	Message resumeSpam(long seconds);

	/**
	 * The address kept connecting under names other connections log in under.
	 *
	 * @param seconds how long the lockout lasts
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Too many attempts to log in under names in use.</white>",
			"<white>Please try again in <green>{seconds}s</green>.</white>",
			"",
			"{@general.footer}"
	})
	Message contestedConnection(long seconds);

	/**
	 * The address registered as many accounts as it may.
	 *
	 * @param maxAccounts how many accounts one address may register
	 * @param seconds     how long until the address may register again, or {@code 0} when it never may
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Too many accounts were registered from your address.</white>",
			"<white>One address may register at most <green>{maxAccounts}</green> accounts.</white>",
			"",
			"{@general.footer}"
	})
	Message accountsPerAddress(int maxAccounts, long seconds);
}
