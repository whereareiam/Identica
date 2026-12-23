package me.whereareiam.identica.addon.social.connection.exception;

import org.jetbrains.annotations.NotNull;

/**
 * The bot could not be reached, or what came back is not an answer of the network's bot.
 */
public class ExchangeException extends Exception {
	public ExchangeException(@NotNull String message) {
		super(message);
	}

	public ExchangeException(@NotNull String message, @NotNull Throwable cause) {
		super(message, cause);
	}
}
