package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What Identica's own commands tell their senders. The help, its pages and what a refused or mistyped command is told
 * are Commandant's texts, {@code commandant.*}.
 */
@Messages("commands")
public interface CommandMessages {
	Reload reload();

	Availability availability();

	Matches matches();

	MigrationCommandMessages migration();

	AccountCommandMessages account();

	SessionCommandMessages session();

	UsernameCommandMessages username();

	/**
	 * Stands where a value is not known.
	 */
	@Default("unknown")
	Message unknown();

	/**
	 * No account answers to what the sender typed.
	 */
	@Default("{@messages.prefix}<white>No account found for <gray>{target}</gray>.</white>")
	Message accountNotFound(String target);

	/**
	 * {@code /identica admin reload}.
	 */
	interface Reload {
		@Default("{@messages.prefix}<white>Configuration reloaded <green>successfully</green>!")
		Message done();

		@Default("{@messages.prefix}<white>An <red>error occurred</red> while reloading: <gray>{error}</gray>")
		Message failed(String error);
	}

	/**
	 * {@code /identica availability username}.
	 */
	interface Availability {
		@Default("{@messages.prefix}<white>Username <gray>{username}</gray> is available.</white>")
		Message free(String username);

		@Default("{@messages.prefix}<white>Username <gray>{username}</gray> is already taken.</white>")
		Message taken(String username);
	}

	/**
	 * The accounts that share the username a sender typed, of which the sender picks one with a click.
	 */
	interface Matches {
		@Default({
				" ",
				" <green><bold>Identica</bold>",
				" ",
				"  <white>Found <gray>{count}</gray> accounts for</white>",
				"  <white>username <gray>{target}</gray></white>",
				" ",
				"  <white>Matches:</white>",
				"{accounts}",
				" "
		})
		Message list(int count, String target, Value accounts);

		@Default("  ▪ <gray>{uniqueId}</gray>: <green>{username}</green>")
		Message account(String uniqueId, String username);
	}
}
