package me.whereareiam.identica.model.auth;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.semantica.Message;

import java.util.List;

@Getter
@ToString
@RequiredArgsConstructor
public class ConnectionDecision {
	private final Status status;
	/**
	 * What the player is told, in order; empty for nothing.
	 */
	private final List<Message> messages;
	/**
	 * What the player is asked for while the connection waits, or {@code null} for nothing.
	 */
	private final Prompt prompt;
	private final String reason;

	public static ConnectionDecision allow() {
		return new ConnectionDecision(Status.ALLOW, List.of(), null, null);
	}

	public static ConnectionDecision waiting(Prompt prompt, List<Message> messages) {
		return new ConnectionDecision(Status.WAIT, List.copyOf(messages), prompt, null);
	}

	public static ConnectionDecision deny(Message message) {
		return deny(List.of(message));
	}

	public static ConnectionDecision deny(List<Message> messages) {
		return new ConnectionDecision(Status.DENY, List.copyOf(messages), null, null);
	}

	public static ConnectionDecision requireReconnect(List<Message> messages) {
		return new ConnectionDecision(Status.REQUIRE_RECONNECT, List.copyOf(messages), null, null);
	}

	public static ConnectionDecision noPending() {
		return new ConnectionDecision(Status.NO_PENDING, List.of(), null, null);
	}

	public enum Status {
		ALLOW,
		WAIT,
		DENY,
		REQUIRE_RECONNECT,
		NO_PENDING
	}
}
