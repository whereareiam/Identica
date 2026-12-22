package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What Identica's other texts build on: they pull these in as {@code {@general.prefix}}, so a change here shows in
 * all of them.
 */
@Messages("general")
public interface IdenticaMessages {
	/**
	 * Stands in front of a line in the chat.
	 */
	@Default("<green>Identica</green> <dark_gray>| ")
	Message prefix();

	/**
	 * First line of a text on the disconnect screen.
	 */
	@Default("<green>ɪᴅᴇɴᴛɪᴄᴀ")
	Message header();

	/**
	 * Last line of a text on the disconnect screen.
	 */
	@Default("<dark_gray>discord.arcadeya.com")
	Message footer();

	/**
	 * No account has the username or UUID an administrator named.
	 */
	@Default("{@general.prefix}<white>No account found for <gray>{target}</gray>.</white>")
	Message accountNotFound(String target);

	/**
	 * Returns the buttons other texts show.
	 */
	Button button();

	/**
	 * The buttons other texts show.
	 */
	interface Button {
		/**
		 * Goes on with what was asked.
		 */
		@Default("<green>[CONFIRM]</green>")
		Message confirm();

		/**
		 * Gives up what was asked.
		 */
		@Default("<red>[CANCEL]</red>")
		Message cancel();
	}
}
