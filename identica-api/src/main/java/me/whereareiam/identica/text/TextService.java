package me.whereareiam.identica.text;

import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;

/**
 * Identica's texts: the messenger that words them in each reader's language, and the texts of each owner, such as a
 * provider or a feature. An owner declares its texts with Semantica's {@code @Messages}; admins change them in
 * {@code languages/<language>/} of the owner's folder and choose how they are shown in its {@code display.yml}.
 *
 * <pre>{@code
 * TextSource texts = textService.add("premium", PremiumMessages.class, dataFolder);
 * identity.send(messages.linked());
 * texts.close();
 * }</pre>
 * A text for one player or the console goes through its {@link Actor#send}. An addon that shows texts in a way of its
 * own, such as dialogs, adds a kind of part to the messenger, see {@link Messenger#parts()}, and a display file that
 * names it, see {@link Messenger#displays()}.
 */
public interface TextService {
	/**
	 * Returns the messenger. It stays the same across reloads and follows the language settings as they are now.
	 *
	 * @return the messenger
	 */
	@NotNull Messenger<Actor, Component> messenger();

	/**
	 * Words the reason a player is disconnected or refused, which can only be a text: the chat of each message, on
	 * lines of their own.
	 *
	 * @param actor    the player, or {@code null} for a connection refused before it became a player, whose reason is
	 *                 in the fallback language
	 * @param messages the messages, in order
	 * @return the reason
	 */
	@NotNull Component reason(@Nullable Actor actor, @NotNull List<Message> messages);

	/**
	 * Tells whether a text exists, for one a player only sees when an administrator wrote it, such as a dialog's own
	 * word for one of Identica's errors.
	 *
	 * @param key the text's key, such as {@code credential.login.invalid}
	 * @return whether any language has it, among the declared defaults and the language files
	 */
	boolean has(@NotNull String key);

	/**
	 * Adds an owner's texts: the defaults its jar declares, below the files of {@code languages/} in its folder, and
	 * its display file, {@code display.yml} in its folder. Adding texts for an owner that has some replaces them.
	 * An owner that shows some of its texts as more than chat ships a {@code display.yml} beside the anchor class; it
	 * is written to the folder when the folder has none.
	 *
	 * @param owner  the owner, such as a provider's ID
	 * @param anchor a class of the owner's jar, whose declared defaults are read
	 * @param folder the owner's folder
	 * @return the added texts, closed when the owner stops
	 */
	@NotNull TextSource add(@NotNull String owner, @NotNull Class<?> anchor, @NotNull Path folder);

	/**
	 * Texts an owner added; closing them takes them away.
	 */
	interface TextSource extends AutoCloseable {
		/**
		 * Takes the texts away.
		 */
		@Override
		void close();
	}
}
