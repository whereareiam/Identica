package me.whereareiam.identica.identity.actor;

import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Whoever runs Identica's commands and receives its texts: a player, who is an {@link Identity}, or the console.
 * Commands take it as their sender, and it shows each text in its own language.
 *
 * <pre>{@code
 * @Command("identica reload")
 * public void reload(Actor sender) {
 *     sender.send(messages.reload().done());
 * }
 * }</pre>
 */
public interface Actor {
	/**
	 * Returns the actor's unique id.
	 *
	 * @return the id of a player's connection, or the console's own fixed id
	 */
	@NotNull UUID getUniqueId();

	/**
	 * Returns the actor's name.
	 *
	 * @return a player's username, or the console's name
	 */
	@NotNull String getUsername();

	/**
	 * Shows a text in the actor's language, in every way its display file gives it, such as chat and a title. A part
	 * a player cannot see yet, such as chat on the loading screen, is shown once they joined a server.
	 *
	 * @param message the text, such as one of a {@code @Messages} interface
	 */
	void send(@NotNull Message message);

	/**
	 * Tells whether the actor has a permission.
	 *
	 * @param permission permission node
	 * @return {@code true} when the permission is granted; the console has every permission
	 */
	boolean hasPermission(@NotNull String permission);

	/**
	 * Returns the language the actor's client reports.
	 *
	 * @return the language, or empty for the console and a client that reported none yet
	 */
	@NotNull Optional<Locale> getLanguage();

	/**
	 * Returns the Adventure audience the actor's texts are shown to.
	 *
	 * @return audience instance
	 */
	@NotNull Audience getAudience();

	/**
	 * Tells whether the actor is the proxy's console, whose texts are written to the log.
	 *
	 * @return {@code true} for the console
	 */
	default boolean isConsole() {
		return false;
	}
}
