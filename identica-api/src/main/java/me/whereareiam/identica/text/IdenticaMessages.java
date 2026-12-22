package me.whereareiam.identica.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What Identica's other texts build on: they pull these in as {@code {@messages.prefix}}, so a change here shows in
 * all of them.
 */
@Messages("messages")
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
}
