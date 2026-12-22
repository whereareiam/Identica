package me.whereareiam.identica.identity.actor;

import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Abstract runner class for Identica identity implementations.
 * Platform-specific modules extend this with concrete implementations.
 */
@SuppressWarnings("unused")
public abstract class Identity extends ConnectionIdentity implements Actor {
	@NotNull
	protected final UUID uniqueId;

	protected Identity(@NotNull UUID uniqueId, @NotNull String username) {
		this(uniqueId, uniqueId, username, null, null);
	}

	protected Identity(@NotNull UUID uniqueId, @NotNull String username, @Nullable String ip) {
		this(uniqueId, uniqueId, username, ip, null);
	}

	protected Identity(
			@NotNull UUID connectionUniqueId,
			@Nullable UUID accountUniqueId,
			@NotNull String username,
			@Nullable String ip
	) {
		this(connectionUniqueId, accountUniqueId, username, ip, null);
	}

	protected Identity(
			@NotNull UUID connectionUniqueId,
			@Nullable UUID accountUniqueId,
			@NotNull String username,
			@Nullable String ip,
			@Nullable Origin origin
	) {
		super(username, ip);
		this.uniqueId = connectionUniqueId;
		setConnectionUniqueId(connectionUniqueId);
		setAccountUniqueId(accountUniqueId);
		setOrigin(origin);
	}

	/**
	 * Returns the Identica unique id for this identity.
	 *
	 * @return unique identity id
	 */
	public @NotNull UUID getUniqueId() {
		return uniqueId;
	}

	/**
	 * Disconnects this identity from the proxy. The client shows the chat text of the reason only.
	 *
	 * @param reasons why the player is disconnected, a text below the other; empty for no reason
	 */
	public abstract void disconnect(@NotNull List<Message> reasons);

	/**
	 * Disconnects this identity from the proxy for one reason.
	 *
	 * @param reason why the player is disconnected, or {@code null} for no reason
	 */
	public final void disconnect(@Nullable Message reason) {
		disconnect(reason != null ? List.of(reason) : List.of());
	}
}
