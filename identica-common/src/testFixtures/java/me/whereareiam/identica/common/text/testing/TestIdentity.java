package me.whereareiam.identica.common.text.testing;

import lombok.Getter;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * A connected player that keeps the messages it was sent and the reasons it was disconnected with, without wording them.
 */
@Getter
public class TestIdentity extends Identity {
	private final List<Message> sent = new ArrayList<>();
	private final List<Message> disconnectReasons = new ArrayList<>();

	/**
	 * Creates a connected player.
	 *
	 * @param connectionUniqueId the connection
	 * @param accountUniqueId the account the connection plays as, or {@code null} while it has none
	 * @param username the player's name
	 */
	public TestIdentity(@NotNull UUID connectionUniqueId, @Nullable UUID accountUniqueId, @NotNull String username) {
		super(connectionUniqueId, accountUniqueId, username, "127.0.0.1");
	}

	@Override
	public void send(@NotNull Message message) {
		sent.add(message);
	}

	@Override
	public void disconnect(@NotNull List<Message> reasons) {
		disconnectReasons.addAll(reasons);
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		return true;
	}

	@Override
	public @NotNull Optional<Locale> getLanguage() {
		return Optional.empty();
	}

	@Override
	public @NotNull Audience getAudience() {
		return Audience.empty();
	}
}
