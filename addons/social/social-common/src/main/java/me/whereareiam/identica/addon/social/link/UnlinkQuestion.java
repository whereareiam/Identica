package me.whereareiam.identica.addon.social.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.InstantSource;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Asks a player in the game whether to remove their link, and removes it once they agree. The answer counts for the link
 * they were asked about, not for one that took its place.
 */
@RequiredArgsConstructor
public final class UnlinkQuestion {
	private static final Duration LIFETIME = Duration.ofMinutes(5);

	private final @NotNull LinkStore links;
	private final @NotNull Unlinking unlinking;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons buttons;
	private final @NotNull InstantSource clock;

	private final Map<UUID, Asked> open = new ConcurrentHashMap<>();

	/**
	 * Returns why an account cannot be unlinked now.
	 *
	 * @param account the account
	 * @return what its player is told, or {@code null} when they can be asked
	 */
	public @Nullable Message refusal(@NotNull UUID account) {
		LinkEntity link = links.find(account).orElse(null);
		if (link == null) return messages.link().refusal().missing();

		return unlinking.isHeld(link) ? messages.link().removal().confirmationOn(platforms.nameOf(link.getPlatform())) : null;
	}

	/**
	 * Opens the question.
	 *
	 * @param account the account
	 * @return the question, or why it cannot be asked
	 */
	public @NotNull Message ask(@NotNull UUID account) {
		LinkEntity link = links.find(account).orElse(null);
		if (link == null) return messages.link().refusal().missing();

		open.put(account, new Asked(Member.of(link), clock.millis() + LIFETIME.toMillis()));
		return messages.link().removal().question(
				link.getUserName(),
				platforms.nameOf(link.getPlatform()),
				buttons.run(messages.button().confirm(), "social-link-remove-confirm"),
				buttons.run(messages.button().cancel(), "social-link-remove-cancel")
		);
	}

	/**
	 * Tells whether the player of an account was asked and has not answered yet.
	 *
	 * @param account the account
	 * @return whether an answer counts
	 */
	public boolean isOpen(@NotNull UUID account) {
		return asked(account, open.get(account)).isPresent();
	}

	/**
	 * Returns the request for the verification code that has to come with the answer.
	 *
	 * @return the text
	 */
	public @NotNull Message codeRequired() {
		return messages.link().removal().code(buttons.line("social-link-remove-confirm"));
	}

	/**
	 * Removes the link the player was asked about.
	 *
	 * @param account the account
	 * @return what its player is told
	 */
	public @NotNull Message confirm(@NotNull UUID account) {
		return asked(account, open.remove(account))
				.map(link -> unlinking.remove(link) ? messages.link().removal().removed() : messages.link().removal().confirmationOn(platforms.nameOf(link.getPlatform())))
				.orElseGet(this::nothingAsked);
	}

	/**
	 * Keeps the link.
	 *
	 * @param account the account
	 * @return what its player is told
	 */
	public @NotNull Message cancel(@NotNull UUID account) {
		return asked(account, open.remove(account)).isPresent() ? messages.link().removal().kept() : nothingAsked();
	}

	/**
	 * Returns the answer to a player who was not asked.
	 *
	 * @return the text
	 */
	public @NotNull Message nothingAsked() {
		return messages.link().removal().nothing(buttons.line("social-link-remove"));
	}

	private Optional<LinkEntity> asked(UUID account, @Nullable Asked asked) {
		if (asked == null || asked.expiresAt() <= clock.millis()) return Optional.empty();

		return links.find(account).filter(link -> Member.of(link).equals(asked.member()));
	}

	private record Asked(Member member, long expiresAt) {
	}
}
