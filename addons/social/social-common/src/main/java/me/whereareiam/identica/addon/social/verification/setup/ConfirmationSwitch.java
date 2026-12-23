package me.whereareiam.identica.addon.social.verification.setup;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.InstantSource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns confirming logins on and off. It takes both sides: the member asks for it on their platform and the player
 * agrees in the game. So a stolen account there cannot turn it off, and neither can someone at an unattended game.
 */
@RequiredArgsConstructor
public final class ConfirmationSwitch {
	private static final Duration REQUEST_LIFETIME = Duration.ofMinutes(5);

	private final @NotNull ConfirmationState state;
	private final @NotNull VerificationService verification;
	private final @NotNull SessionService sessions;
	private final @NotNull OnlinePlayers players;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons buttons;
	private final @NotNull InstantSource clock;

	private final Map<UUID, Request> requests = new ConcurrentHashMap<>();

	/**
	 * Asks the player in the game to agree to what the member chose on their platform.
	 *
	 * @param link the account's link
	 * @param message says whether to turn it on or off
	 * @return whether the player was asked
	 */
	public @NotNull NetworkMessage.NetworkMessageBuilder request(@NotNull LinkEntity link, @NotNull BotMessage message) {
		UUID account = link.getUniqueId();
		if (message.getOn() == null) return ActionStatus.FAILED.result();
		if (message.getOn() == state.isOn(account)) return ActionStatus.OK.result();

		Identity player = players.loggedIn(account).orElse(null);
		String provider = player == null ? null : provider(player, account);
		if (provider == null) return ActionStatus.NOT_ONLINE.result();
		if (message.getOn() && !verification.isMethodAvailable(provider, LinkedMethod.ID)) return ActionStatus.NOT_AVAILABLE.result();

		String platform = platforms.nameOf(link.getPlatform());
		Request request = new Request(message.getOn(), provider, platform, clock.millis() + REQUEST_LIFETIME.toMillis());
		requests.put(account, request);
		ask(player, account, request);

		return ActionStatus.ASK_IN_GAME.result();
	}

	/**
	 * Turns confirming off, when the member asked for it a moment ago.
	 *
	 * @param player the player, who is logged in
	 * @param account their account
	 */
	public void turnOff(@NotNull Identity player, @NotNull UUID account) {
		Request request = requests.remove(account);
		if (request == null || request.on() || request.expiresAt() <= clock.millis()) {
			player.send(messages.confirmation().toggle().nothing());
			return;
		}

		state.turnOff(account);
		player.send(messages.confirmation().toggle().disabled(request.platform()));
	}

	/**
	 * Changes nothing.
	 *
	 * @param player the player, who is logged in
	 * @param account their account
	 */
	public void cancel(@NotNull Identity player, @NotNull UUID account) {
		requests.remove(account);
		player.send(messages.confirmation().toggle().unchanged());
	}

	/**
	 * Uses the method once the player kept its recovery codes, also when another method was used so far: the member
	 * asked for this one.
	 *
	 * @param account the account that finished setting the method up
	 */
	public void enrolled(@NotNull UUID account) {
		Request request = requests.remove(account);
		if (request == null || !request.on() || request.expiresAt() <= clock.millis()) return;

		verification.selectMethod(account, request.provider(), LinkedMethod.ID);
	}

	private void ask(Identity player, UUID account, Request request) {
		SocialMessages.Confirmation.Toggle wording = messages.confirmation().toggle();
		Value cancel = buttons.run(messages.button().cancel(), "social-confirmation-cancel");
		if (!request.on()) {
			player.send(wording.disable(request.platform(), buttons.run(messages.button().confirm(), "social-confirmation-off"), cancel));
			return;
		}

		boolean enrolled = verification.findEnrollments(account).stream()
				.anyMatch(enrollment -> LinkedMethod.ID.equalsIgnoreCase(enrollment.getMethodId()));
		player.send(wording.enable(request.platform(), enrolled
				? buttons.run(messages.button().confirm(), "verification-use", request.provider(), LinkedMethod.ID)
				: buttons.run(messages.button().confirm(), "verification-enroll", LinkedMethod.ID), cancel));
	}

	private String provider(Identity player, UUID account) {
		return sessions.findByConnection(account, SessionConnection.of(player.getUniqueId())).join()
				.map(Session::getProviderId)
				.orElse(null);
	}

	private record Request(boolean on, String provider, String platform, long expiresAt) {
	}
}
