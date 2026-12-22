package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The titles after a completed login that read the same for every provider. A provider's own texts refer to them, such
 * as {@code {@login.completion.title.registration}}, so an administrator words them once.
 */
@Messages("login.completion")
public interface CompletionMessages {
	/**
	 * Returns the large lines.
	 */
	Title title();

	/**
	 * Returns the lines below them.
	 */
	Subtitle subtitle();

	/**
	 * The large line.
	 */
	interface Title {
		/**
		 * An earlier session was reused.
		 */
		@Default("<gold><bold>Session Restored</bold></gold>")
		Message recognition();

		/**
		 * The player registered.
		 */
		@Default("<gold><bold>Registered</bold></gold>")
		Message registration();

		/**
		 * The account moved to another provider.
		 */
		@Default("<gold><bold>Migrated</bold></gold>")
		Message migration();
	}

	/**
	 * The line below it.
	 */
	interface Subtitle {
		/**
		 * The player logged in.
		 */
		@Default("<dark_gray>You were authenticated.</dark_gray>")
		Message authentication();
	}
}
