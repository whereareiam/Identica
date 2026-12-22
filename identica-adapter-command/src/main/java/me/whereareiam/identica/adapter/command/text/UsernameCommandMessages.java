package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;

import java.util.Date;

/**
 * The texts of {@code /identica admin username}.
 */
public interface UsernameCommandMessages {
	@Default({
			" ",
			" <green><bold>Identica</bold>",
			" ",
			"  <white>Usernames shared by several accounts: <gray>{count}</gray></white>",
			"{usernames}",
			" ",
			"  <gray>Each account still logs in through its own provider.</gray>",
			"  <gray>To leave a username to one account, rename the others</gray>",
			"  <gray>with <white>/identica admin username rename</white> and their UUID.</gray>",
			" "
	})
	Message duplicates(int count, Value usernames);

	@Default("   <dark_gray>▪</dark_gray> <green>{username}</green> <gray>({count} accounts)</gray>")
	Message duplicate(String username, int count);

	/**
	 * One account of a shared username.
	 *
	 * @param uniqueId  the account, which starts the command to rename it when clicked
	 * @param username  its name
	 * @param providers the providers it logs in with
	 * @param lastSeen  when the player last joined
	 * @return the text
	 */
	@Default({
			"     <gray>[{uniqueId}]</gray> <white>{username}</white>",
			"       <white>Providers: <green>{providers}</green> <gray>| <white>Last seen: <green>{lastSeen, date, dd.MM.yyyy HH:mm:ss}"
	})
	Message holder(Value uniqueId, String username, String providers, Date lastSeen);

	/**
	 * One account of a shared username whose player never joined.
	 *
	 * @param uniqueId  the account, which starts the command to rename it when clicked
	 * @param username  its name
	 * @param providers the providers it logs in with
	 * @return the text
	 */
	@Default({
			"     <gray>[{uniqueId}]</gray> <white>{username}</white>",
			"       <white>Providers: <green>{providers}</green> <gray>| <white>Last seen: <green>-"
	})
	Message unseenHolder(Value uniqueId, String username, String providers);

	@Default("{@messages.prefix}<white>No two accounts share a username.</white>")
	Message noDuplicates();

	@Default("{@messages.prefix}<white><gray>{username}</gray> is not a username: use 3 to 16 letters, digits or underscores.</white>")
	Message invalid(String username);

	@Default("{@messages.prefix}<white>Account <gray>{holder}</gray> holds the username <gray>{username}</gray> already.</white>")
	Message taken(String holder, String username);

	@Default("{@messages.prefix}<white>Renamed <gray>{previous}</gray> to <green>{username}</green> [<gray>{uniqueId}</gray>]. Identica keeps this name until it is renamed by hand again.</white>")
	Message renamed(String previous, String username, String uniqueId);
}
