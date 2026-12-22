package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;

/**
 * The texts of {@code /identica admin clear}, {@code delete} and {@code reservation}.
 */
public interface AccountCommandMessages {
	Clear clear();

	Delete delete();

	Reservation reservation();

	/**
	 * {@code /identica admin clear}, which has to be confirmed.
	 */
	interface Clear {
		@Default({
				" ",
				" <green><bold>Identica</bold>",
				" ",
				"  <white>Clear request for <aqua>{target}</aqua></white>",
				"  <white>UUID: <gray>{uniqueId}</gray></white>",
				" ",
				"  {confirm}       {cancel}",
				" "
		})
		Message request(String target, String uniqueId, Value confirm, Value cancel);

		@Default("<green>[CONFIRM]</green>")
		Message confirm();

		@Default("<red>[CANCEL]</red>")
		Message cancel();

		@Default("{@messages.prefix}<white>No pending clear request.</white>")
		Message noPending();

		@Default("{@messages.prefix}<white>Clear request expired, please run the command again.</white>")
		Message expired();

		@Default("{@messages.prefix}<white>Clear request cancelled.</white>")
		Message cancelled();

		@Default("{@messages.prefix}<white>Cleared the sessions of <gray>{uniqueId}</gray>.</white>")
		Message done(String uniqueId);

		@Default("{@messages.prefix}<white>An <red>error occurred</red> while clearing: <gray>{error}</gray></white>")
		Message failed(String error);
	}

	/**
	 * {@code /identica admin delete}, which has to be confirmed.
	 */
	interface Delete {
		@Default({
				" ",
				" <green><bold>Identica</bold>",
				" ",
				"  <white>Delete request for <aqua>{target}</aqua></white>",
				"  <white>UUID: <gray>{uniqueId}</gray></white>",
				" ",
				"  {confirm}       {cancel}",
				" "
		})
		Message request(String target, String uniqueId, Value confirm, Value cancel);

		@Default("<green>[CONFIRM]</green>")
		Message confirm();

		@Default("<red>[CANCEL]</red>")
		Message cancel();

		@Default("{@messages.prefix}<white>No pending delete request.</white>")
		Message noPending();

		@Default("{@messages.prefix}<white>Delete request expired, please run the command again.</white>")
		Message expired();

		@Default("{@messages.prefix}<white>Delete request cancelled.</white>")
		Message cancelled();

		@Default("{@messages.prefix}<white>Deleted account <gray>{uniqueId}</gray>.</white>")
		Message done(String uniqueId);

		@Default("{@messages.prefix}<white>An <red>error occurred</red> while deleting: <gray>{error}</gray></white>")
		Message failed(String error);
	}

	/**
	 * {@code /identica admin reservation}.
	 */
	interface Reservation {
		@Default("{@messages.prefix}<white>Reserved <gray>{username}</gray> for <gray>{uniqueId}</gray>.</white>")
		Message set(String username, String uniqueId);

		@Default("{@messages.prefix}<white>Reservation <gray>{username}</gray> points to <gray>{uniqueId}</gray>.</white>")
		Message info(String username, String uniqueId);

		@Default("{@messages.prefix}<white>Deleted reservation <gray>{username}</gray>.</white>")
		Message deleted(String username);

		@Default("{@messages.prefix}<white>No reservation found for <gray>{username}</gray>.</white>")
		Message notFound(String username);

		@Default("{@messages.prefix}<white>Invalid reservation key <gray>{username}</gray>.</white>")
		Message invalid(String username);
	}
}
