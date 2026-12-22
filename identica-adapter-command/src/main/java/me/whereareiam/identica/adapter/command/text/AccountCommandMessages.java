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

		@Default("{@general.button.confirm}")
		Message confirm();

		@Default("{@general.button.cancel}")
		Message cancel();

		@Default("{@general.prefix}<white>No pending clear request.</white>")
		Message noPending();

		@Default("{@general.prefix}<white>Clear request expired, please run the command again.</white>")
		Message expired();

		@Default("{@general.prefix}<white>Clear request cancelled.</white>")
		Message cancelled();

		@Default("{@general.prefix}<white>Cleared the sessions of <gray>{uniqueId}</gray>.</white>")
		Message done(String uniqueId);

		@Default("{@general.prefix}<white>An <red>error occurred</red> while clearing: <gray>{error}</gray></white>")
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

		@Default("{@general.button.confirm}")
		Message confirm();

		@Default("{@general.button.cancel}")
		Message cancel();

		@Default("{@general.prefix}<white>No pending delete request.</white>")
		Message noPending();

		@Default("{@general.prefix}<white>Delete request expired, please run the command again.</white>")
		Message expired();

		@Default("{@general.prefix}<white>Delete request cancelled.</white>")
		Message cancelled();

		@Default("{@general.prefix}<white>Deleted account <gray>{uniqueId}</gray>.</white>")
		Message done(String uniqueId);

		@Default("{@general.prefix}<white>An <red>error occurred</red> while deleting: <gray>{error}</gray></white>")
		Message failed(String error);
	}

	/**
	 * {@code /identica admin reservation}.
	 */
	interface Reservation {
		@Default("{@general.prefix}<white>Reserved <gray>{username}</gray> for <gray>{uniqueId}</gray>.</white>")
		Message set(String username, String uniqueId);

		@Default("{@general.prefix}<white>Reservation <gray>{username}</gray> points to <gray>{uniqueId}</gray>.</white>")
		Message info(String username, String uniqueId);

		@Default("{@general.prefix}<white>Deleted reservation <gray>{username}</gray>.</white>")
		Message deleted(String username);

		@Default("{@general.prefix}<white>No reservation found for <gray>{username}</gray>.</white>")
		Message notFound(String username);

		@Default("{@general.prefix}<white>Invalid reservation key <gray>{username}</gray>.</white>")
		Message invalid(String username);
	}
}
