package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;

import java.util.Date;

/**
 * The texts of {@code /identica admin session}.
 */
public interface SessionCommandMessages {
	@Default({
			" ",
			" <green><bold>Identica</bold>",
			" ",
			"  <white>Active sessions:</white>",
			"{sessions}",
			" "
	})
	Message list(Value sessions);

	/**
	 * One session of the list.
	 *
	 * @param uniqueId the account, which shows the session's details when clicked
	 * @param provider the provider the player logged in with
	 * @param username the player's name
	 * @param server   the proxy that holds the session
	 * @return the text
	 */
	@Default({
			"   <dark_gray>▪</dark_gray> <gray>[{uniqueId}]</gray>",
			"     <white>Provider: <green>{provider} <gray>| <white>Username: <green>{username} <gray>| <white>Proxy: <green>{server}"
	})
	Message entry(Value uniqueId, Value provider, Value username, Value server);

	@Default("{@messages.prefix}<white>No active sessions.</white>")
	Message empty();

	@Default({
			" ",
			" <green><bold>Identica</bold>",
			" ",
			"  <white>Session information for <aqua>{username}</aqua></white>",
			" ",
			"  <gray>Information:</gray>",
			"   <white>UUID: <gray>{uniqueId}</gray></white>",
			"   <white>Subject: <gray>{subject}</gray></white>",
			"   <white>Session: <gray>{session}</gray></white>",
			" ",
			"   <white>Provider: <gray>{provider}</gray></white>",
			"   <white>IP: <gray>{ip}</gray></white>",
			"   <white>Proxy: <gray>{server}</gray></white>",
			"   <white>Connection: <gray>{connection}</gray></white>",
			" ",
			"   <white>Created: <gray>{created, date, dd.MM.yyyy HH:mm:ss}</gray></white>",
			" ",
			"  <gray>Username:</gray>",
			"   <white>Original: <gray>{original}</gray></white>",
			"   <white>Effective: <gray>{effective}</gray></white>",
			" "
	})
	Message info(
			Value username,
			String uniqueId,
			Value subject,
			Value session,
			Value provider,
			Value ip,
			Value server,
			Value connection,
			Date created,
			Value original,
			Value effective
	);

	@Default("{@messages.prefix}<white>No active session found for <gray>{target}</gray>.</white>")
	Message notFound(String target);

	@Default("{@messages.prefix}<white>Ended session for <gray>{username}</gray> [<gray>{uniqueId}</gray>].</white>")
	Message ended(Value username, String uniqueId);
}
