package me.whereareiam.identica.testing.fixture;

import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;

import java.util.UUID;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A player who links their account to Discord, step by step as the journeys need it.
 */
public final class SocialPlayer {
	public static final String PASSWORD = "Secret-123";

	private final Journey journey;
	private final SocialBot bot;

	private SocialPlayer(Journey journey, SocialBot bot) {
		this.journey = journey;
		this.bot = bot;
	}

	/**
	 * Registers a new player and leaves them in the lobby.
	 */
	public static SocialPlayer registered(Journey journey, SocialBot bot) {
		journey.join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));

		return new SocialPlayer(journey, bot);
	}

	/**
	 * Registers a new player and links them to {@link SocialBot#MEMBER}.
	 */
	public static SocialPlayer linked(Journey journey, SocialBot bot) {
		return registered(journey, bot).links();
	}

	public Journey journey() {
		return journey;
	}

	public UUID account() {
		return journey.profile().uniqueId();
	}

	/**
	 * Asks for a code, enters it in Discord and agrees in the game.
	 */
	public SocialPlayer links() {
		assertEquals("ASK_IN_GAME", bot.asks(SocialBot.request("link.redeem", null).code(code()).build()).getStatus());
		journey.sees(m -> m.social().link().question().message(SocialBot.MEMBER_NAME, "Discord", m.anyValue("confirm"), m.anyValue("cancel")))
				.command("link confirm")
				.sees(m -> m.social().link().question().linked(SocialBot.MEMBER_NAME, "Discord"));
		NetworkMessage created = bot.receives("link.created");
		assertEquals(SocialBot.MEMBER, created.getUser());
		assertEquals(account().toString(), created.getAccount().getId());

		return this;
	}

	/**
	 * Asks for a code to enter in Discord.
	 */
	public String code() {
		return journey.command("link")
				.sees(m -> m.social().link().code().message("Discord", m.any("code"), 5, Value.nested(m.social().link().code().copy())))
				.reads("code");
	}

	/**
	 * Turns on confirming logins, from Discord and in the game, and returns one of the recovery codes.
	 */
	public String confirmsLogins() {
		// Only the proxy the player is on can ask them.
		assertEquals(1, bot.asksEveryProxy(() -> SocialBot.request("confirmation.set", account()).on(true).build()).stream()
				.filter(result -> result.getStatus().equals("ASK_IN_GAME"))
				.count());
		String codes = journey
				.sees(m -> m.social().confirmation().toggle().enable("Discord", m.anyValue("confirm"), m.anyValue("cancel")))
				.command("2fa enroll social")
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"),
						Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.reads("codes");
		journey.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled("Linked account"));

		return codes.strip().split("\\s+")[0];
	}

	/**
	 * Sets up an authenticator app, so protected actions need a code.
	 */
	public Protected usesAnAuthenticator() {
		Authenticator app = Authenticator.of(journey.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		String codes = journey.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"),
						Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.reads("codes");
		journey.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME));

		return new Protected(app, codes.strip().split("\\s+")[0]);
	}

	/**
	 * Asks to remove the link, which the game asks about first.
	 */
	public Journey asksToUnlink() {
		return journey.command("link remove")
				.sees(m -> m.social().link().removal().question(SocialBot.MEMBER_NAME, "Discord", m.anyValue("confirm"), m.anyValue("cancel")));
	}

	/**
	 * Comes back and enters the password, after which the login waits for Discord.
	 */
	public Journey returnsToTheQuestion() {
		return journey.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD);
	}

	/**
	 * What an account with two-factor verification is protected with.
	 *
	 * @param app the authenticator app
	 * @param recoveryCode a code for when the app is lost
	 */
	public record Protected(Authenticator app, String recoveryCode) {
	}
}
