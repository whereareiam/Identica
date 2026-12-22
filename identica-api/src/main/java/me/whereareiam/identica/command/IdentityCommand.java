package me.whereareiam.identica.command;

import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base of a command only players can use, such as one about their own account.
 */
public abstract class IdentityCommand {
	/**
	 * Returns the player who ran the command, and tells anyone else, such as the console, that only players can.
	 *
	 * @param sender who ran the command
	 * @param playerOnly what a sender who is no player is told
	 * @return the player, or {@code null} when the sender is none
	 */
	protected final @Nullable Identity requireIdentity(@NotNull Actor sender, @NotNull Message playerOnly) {
		if (sender instanceof Identity identity) return identity;

		sender.send(playerOnly);
		return null;
	}
}
