package me.whereareiam.identica.command;

import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public abstract class SessionBoundCommand extends IdentityCommand {
	protected final @Nullable Session requireCurrentSession(@NotNull Identity identity) {
		UUID accountUniqueId = requireAccountUniqueId(identity);
		if (accountUniqueId == null) {
			identity.send(sessionRequired());
			return null;
		}

		Session session = sessionService()
				.findByConnection(accountUniqueId, SessionConnection.of(identity.getUniqueId()))
				.join()
				.orElse(null);
		if (session != null) return session;

		identity.send(sessionRequired());
		return null;
	}

	protected final @Nullable UUID requireAccountUniqueId(@NotNull Identity identity) {
		UUID accountUniqueId = identity.getAccountUniqueId();
		if (accountUniqueId != null) return accountUniqueId;

		identity.send(sessionRequired());
		return null;
	}

	protected abstract @NotNull SessionService sessionService();

	/**
	 * Returns what a player without a session is told.
	 *
	 * @return the text, such as {@code SessionMessages#required()}
	 */
	protected abstract @NotNull Message sessionRequired();
}
