package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The choice of how a scenario gets done, such as registering with a password or a Minecraft account.
 */
@Messages("login.provider-choice")
public interface ProviderChoiceMessages {
	/**
	 * Asks the player to pick an option.
	 *
	 * @param options the options, a {@link #option} each
	 * @return the text
	 */
	@Default({
			" ",
			" <green><bold>Identica</bold>",
			"  <white>Select an authentication method for account</white>",
			"  <white>It can be changed later on.</white>",
			" ",
			"  <gray>Available providers:</gray>",
			"{options}",
			" "
	})
	Message choice(Value options);

	/**
	 * One option of the choice. A click on it picks it.
	 *
	 * @param name        its name
	 * @param description what it does
	 * @return the text
	 */
	@Default("   <dark_gray>▪ <gray>[{name}]:</gray> <white>{description}")
	Message option(Value name, Message description);

	/**
	 * One option of the choice that has no description. A click on it picks it.
	 *
	 * @param name its name
	 * @return the text
	 */
	@Default("   <dark_gray>▪ <gray>[{name}]</gray>")
	Message plainOption(Value name);

	/**
	 * No option is left to choose from.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>No providers available for this account.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message empty();

	/**
	 * The player picked an option while nothing waited for a choice.
	 */
	@Default("{@general.prefix}<white>No pending enrollment available.</white>")
	Message noPending();

	/**
	 * The pick finished the scenario.
	 */
	@Default("{@general.prefix}<white>Enrollment completed.</white>")
	Message completed();
}
