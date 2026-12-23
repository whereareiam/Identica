package me.whereareiam.identica.addon.social.connection;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.document.AccountDocument;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.link.Member;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.InstantSource;

/**
 * Tells the bots what happens on the network, each only what concerns the members of its platform. Each message
 * is kept only as long as it is of use: a result until the bot stopped waiting for it, a question until it expires,
 * news for an hour.
 */
@RequiredArgsConstructor
public final class NetworkNews {
	private static final Duration RESULT = Duration.ofSeconds(15);
	private static final Duration NEWS = Duration.ofHours(1);

	private final @NotNull Platforms platforms;
	private final @NotNull InstantSource clock;

	public void result(@NotNull String platform, @NotNull NetworkMessage result) {
		tell(platform, result, clock.millis() + RESULT.toMillis());
	}

	public void linkCreated(@NotNull Member member, @NotNull AccountDocument account) {
		aboutLink("link.created", member, account);
	}

	public void linkRemoved(@NotNull Member member, @NotNull AccountDocument account) {
		aboutLink("link.removed", member, account);
	}

	/** The player said in the game that the member who entered their code is not them. */
	public void linkDeclined(@NotNull Member member, @NotNull AccountDocument account) {
		aboutLink("link.declined", member, account);
	}

	/**
	 * Asks a member whether a login is theirs.
	 *
	 * @param member the member
	 * @param question the question, whose type is set here
	 * @param expiresAt until when an answer is of use, in epoch milliseconds
	 */
	public void loginQuestion(@NotNull Member member, @NotNull NetworkMessage.NetworkMessageBuilder question, long expiresAt) {
		tell(member.platform(), question.type("login.question").user(member.user()).askedAt(clock.millis()).expiresAt(expiresAt).build(), expiresAt);
	}

	/**
	 * Withdraws a question that no longer needs an answer.
	 *
	 * @param member the member who was asked
	 * @param question the question's id
	 * @param reason why, as the protocol names it
	 */
	public void loginClosed(@NotNull Member member, @NotNull String question, @NotNull String reason) {
		news(member, NetworkMessage.builder().type("login.closed").question(question).reason(reason));
	}

	public void loginNotice(@NotNull Member member, @NotNull NetworkMessage.NetworkMessageBuilder notice) {
		news(member, notice.type("login.notice").user(member.user()).at(clock.millis()));
	}

	private void aboutLink(String type, Member member, AccountDocument account) {
		news(member, NetworkMessage.builder().type(type).user(member.user()).account(account));
	}

	private void news(Member member, NetworkMessage.NetworkMessageBuilder message) {
		tell(member.platform(), message.build(), clock.millis() + NEWS.toMillis());
	}

	/** A platform that is gone from the settings has no bot to tell. */
	private void tell(String platform, NetworkMessage message, long expiresAt) {
		platforms.find(platform).ifPresent(told -> told.getOutbox().add(message, expiresAt));
	}
}
