package me.whereareiam.identica.addon.social.action;

import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import org.jetbrains.annotations.NotNull;

/**
 * How an action of the bot ended. The names are part of the protocol.
 */
public enum ActionStatus {
	OK,
	/** The player has to agree in the game. */
	ASK_IN_GAME,
	/** The account is not on this proxy. */
	NOT_ONLINE,
	NOT_LINKED,
	ALREADY_LINKED,
	TOO_MANY_ACCOUNTS,
	UNKNOWN_CODE,
	TOO_MANY_TRIES,
	/** Confirming logins has to be turned off first. */
	CONFIRMATION_ON,
	/** This network or account does not have what was asked for. */
	NOT_AVAILABLE,
	/** The login no longer waits for an answer. */
	NOT_WAITING,
	UNKNOWN_ACTION,
	FAILED;

	/**
	 * Starts a result with this status, for the action to add what its type returns.
	 *
	 * @return the result, without the request it answers
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder result() {
		return NetworkMessage.builder().type("result").status(name());
	}
}
