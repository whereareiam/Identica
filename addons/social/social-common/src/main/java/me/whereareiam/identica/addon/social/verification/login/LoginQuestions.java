package me.whereareiam.identica.addon.social.verification.login;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.InstantSource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The logins on this proxy that wait for a member's answer. A question is answered once, by the member it was
 * asked, before it expires, and only for the connection it was asked about: whoever joins again is asked again.
 */
@RequiredArgsConstructor
public final class LoginQuestions {
	private final @NotNull NetworkNews news;
	private final @NotNull AccountNames names;
	private final @NotNull InstantSource clock;

	private final Map<String, LoginQuestion> open = new HashMap<>();
	/** Connections whose login was just confirmed, whose member needs no notice about it. */
	private final Set<UUID> confirmed = new HashSet<>();

	/**
	 * Asks the member an account is linked to about a login.
	 *
	 * @param link the account's link
	 * @param connection the player's connection
	 * @param address the address the player joined from
	 * @param expiresAt until when an answer counts, in epoch milliseconds
	 * @return the question's id
	 */
	public @NotNull String ask(@NotNull LinkEntity link, @NotNull UUID connection, @Nullable String address, long expiresAt) {
		String id = UUID.randomUUID().toString();
		synchronized (this) {
			long now = clock.millis();
			open.values().removeIf(question -> question.expiresAt() <= now);
			open.values().removeIf(question -> question.account().equals(link.getUniqueId()) && isWithdrawn(question));
			open.put(id, new LoginQuestion(id, link.getUniqueId(), connection, Member.of(link), expiresAt));
		}

		news.loginQuestion(Member.of(link), NetworkMessage.builder()
				.question(id)
				.account(names.of(link.getUniqueId()))
				.address(address), expiresAt);
		return id;
	}

	private boolean isWithdrawn(LoginQuestion question) {
		news.loginClosed(question.member(), question.id(), "REPLACED");
		return true;
	}

	/**
	 * Takes a question out for its answer, so that it cannot be answered twice.
	 *
	 * @param id the question's id
	 * @param member the member who answers
	 * @return the question, or empty when it does not wait for this member's answer
	 */
	synchronized @NotNull Optional<LoginQuestion> take(@Nullable String id, @NotNull Member member) {
		LoginQuestion question = open.get(id);
		if (question == null || !question.member().equals(member)) return Optional.empty();

		open.remove(id);
		return question.expiresAt() > clock.millis() ? Optional.of(question) : Optional.empty();
	}

	synchronized @NotNull Optional<LoginQuestion> find(@Nullable String id) {
		return Optional.ofNullable(open.get(id));
	}

	/**
	 * Withdraws a question that was settled in the game.
	 *
	 * @param id the question's id, or {@code null} when nobody was asked
	 */
	synchronized void answeredInGame(@Nullable String id) {
		LoginQuestion question = open.remove(id);
		if (question != null) news.loginClosed(question.member(), id, "ANSWERED");
	}

	synchronized void confirmed(@NotNull UUID connection) {
		confirmed.add(connection);
	}

	/**
	 * Tells whether a login was confirmed by the member. Tells it once.
	 *
	 * @param connection the player's connection
	 * @return whether the member said a moment ago that the login is theirs
	 */
	public synchronized boolean takeConfirmed(@NotNull UUID connection) {
		return confirmed.remove(connection);
	}

	/**
	 * Withdraws the question of a player who left.
	 *
	 * @param connection the player's connection
	 */
	public synchronized void left(@NotNull UUID connection) {
		confirmed.remove(connection);
		open.values().removeIf(question -> {
			if (!question.connection().equals(connection)) return false;

			news.loginClosed(question.member(), question.id(), "LEFT");
			return true;
		});
	}
}
