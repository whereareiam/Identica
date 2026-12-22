package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What a player is told about moving their account to another provider.
 */
@Messages("migration")
public interface MigrationMessages {
	/**
	 * The pending migration was cancelled.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Your pending migration was cancelled.</white>",
			"<white>You are still using your previous login provider.</white>",
			"",
			"{@messages.footer}"
	})
	Message cancelled();

	/**
	 * The migration cannot start, because the username belongs to another account.
	 */
	@Default("{@messages.prefix}<white>Username is not available. Migration is locked.</white>")
	Message locked();
}
