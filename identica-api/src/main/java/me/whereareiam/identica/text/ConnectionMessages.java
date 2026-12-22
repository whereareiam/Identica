package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why a connection is refused before a scenario begins.
 */
@Messages("login.connection")
public interface ConnectionMessages {
	/**
	 * A handshake policy refused the connection without a reason of its own.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Connection handshake was denied.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message handshakeDenied();

	/**
	 * Preparing the connection ended without a decision.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Unable to evaluate prepare policy.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message policyMissing();

	/**
	 * No provider is loaded and enabled.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>No providers available, if this issue persists",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message noProvidersAvailable();

	/**
	 * No provider takes the connection.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>No providers matched, if this issue persists",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message noProvidersMatched();

	/**
	 * The server the player is sent to does not exist. In a scenario, {@link ScenarioMessages#missingServer} is told.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>No target server available for routing</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message missingServer();
}
