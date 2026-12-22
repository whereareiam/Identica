package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why a connection is refused before a scenario begins.
 */
@Messages("connection")
public interface ConnectionMessages {
	/**
	 * A handshake policy refused the connection without a reason of its own.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Connection handshake was denied.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message handshakeDenied();

	/**
	 * Preparing the connection ended without a decision.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to evaluate prepare policy.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message policyMissing();

	/**
	 * No provider is loaded and enabled.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>No providers available, if this issue persists",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message noProvidersAvailable();

	/**
	 * No provider takes the connection.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>No providers matched, if this issue persists",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message noProvidersMatched();

	/**
	 * The server the player is sent to does not exist. In a scenario, {@link ScenarioMessages#missingServer} is told.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>No target server available for routing</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message missingServer();
}
