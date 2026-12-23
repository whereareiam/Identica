package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.logging.LoggingHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Waits until a member enters the code of a player on this proxy, then asks the player whether that is them. The bot
 * may have given the code to another proxy, so this reads the database, and only while a player here has a code.
 */
@RequiredArgsConstructor
public final class CodeWatch implements AutoCloseable {
	private final @NotNull Duration interval;
	private final @NotNull LinkCodeStore codes;
	private final @NotNull Platforms platforms;
	private final @NotNull OnlinePlayers players;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons buttons;
	private final @NotNull LoggingHelper logger;

	private final Map<UUID, String> open = new HashMap<>();
	private @Nullable Thread thread;

	/**
	 * Waits for a code to be entered. An earlier code of the account is no longer waited for.
	 *
	 * @param account the account
	 * @param hash the code's hash
	 */
	public synchronized void add(@NotNull UUID account, @NotNull String hash) {
		open.put(account, hash);
		if (thread == null) thread = Thread.ofVirtual().name("identica-social-codes").start(this::run);
	}

	@Override
	public synchronized void close() {
		open.clear();
		if (thread != null) thread.interrupt();
	}

	private void run() {
		try {
			while (!isIdle()) {
				Thread.sleep(interval);
				check();
			}
		} catch (InterruptedException closed) {
			Thread.currentThread().interrupt();
		}
	}

	private synchronized boolean isIdle() {
		if (!open.isEmpty()) return false;

		thread = null;
		return true;
	}

	/** Looks at every open code once. */
	void check() {
		Map<UUID, String> current;
		synchronized (this) {
			current = Map.copyOf(open);
		}

		current.forEach((account, hash) -> {
			try {
				if (isSettled(account, hash)) forget(account, hash);
			} catch (RuntimeException failure) {
				logger.warn("Could not look for an entered link code: %s", failure);
			}
		});
	}

	private synchronized void forget(UUID account, String hash) {
		open.remove(account, hash);
	}

	private boolean isSettled(UUID account, String hash) {
		Optional<Identity> player = players.loggedIn(account);
		if (player.isEmpty()) {
			codes.consume(hash);
			return true;
		}

		Optional<LinkCodeEntity> code = codes.find(hash);
		if (code.isEmpty()) {
			player.get().getAudience().clearTitle();
			player.get().send(messages.link().code().expired());
			return true;
		}
		if (code.get().getUserId() == null) return false;

		ask(player.get(), code.get());
		return true;
	}

	private void ask(Identity player, LinkCodeEntity code) {
		player.send(messages.link().question().message(
				code.getUserName(),
				platforms.nameOf(code.getPlatform()),
				buttons.run(messages.button().confirm(), "social-link-confirm"),
				buttons.run(messages.button().cancel(), "social-link-cancel")
		));
	}
}
