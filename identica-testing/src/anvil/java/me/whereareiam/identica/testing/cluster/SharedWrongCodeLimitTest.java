package me.whereareiam.identica.testing.cluster;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.IdenticaCluster;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Test;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_A;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_B;

/**
 * Wrong codes are counted for the whole network, with only the database between the proxies: neither reconnecting nor
 * changing the proxy or the command gives a player new tries. Wrong codes in the game do not keep anyone from logging
 * in.
 */
class SharedWrongCodeLimitTest {
	private static final String PASSWORD = "Secret-123";

	@Test
	@IdenticaCluster(replication = false, configure = Authenticator.ShortPeriod.class)
	void limitsProtectedActionsAcrossProxiesAndLeavesTheLoginAlone(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		Journey throughA = loggedIn(alice.journey().rejoin(), alice.app());
		disabling(throughA);
		wrongCode(throughA, alice.app());
		wrongCode(throughA, alice.app());
		throughA.leave();

		Journey throughB = loggedIn(Journey.offline(anvil, "Alice", PROXY_B).join(), alice.app());
		disabling(throughB);
		wrongCode(throughB, alice.app());
		wrongCode(throughB, alice.app());
		throughB.command("2fa confirm " + alice.app().wrongCode())
				.sees(m -> m.verification().tooManyWrongCodes(0).with("seconds", m.any("seconds")))
				.command("2fa confirm " + alice.app().nextCode())
				.sees(m -> m.verification().tooManyWrongCodes(0).with("seconds", m.any("seconds")))
				.leave();

		loggedIn(alice.journey().rejoin(), alice.app())
				.command("2fa disable totp")
				.sees(m -> m.verification().tooManyWrongCodes(0).with("seconds", m.any("seconds")));
	}

	@Test
	@IdenticaCluster(replication = false, configure = Authenticator.ShortPeriod.class)
	void limitsLoginsAcrossProxies(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		Journey throughA = codePrompt(alice.journey().rejoin());
		wrongCode(throughA, alice.app());
		wrongCode(throughA, alice.app());
		wrongCode(throughA, alice.app());
		throughA.leave();

		Journey throughB = codePrompt(Journey.offline(anvil, "Alice", PROXY_B).join());
		wrongCode(throughB, alice.app());
		throughB.command("2fa confirm " + alice.app().wrongCode())
				.kickedWith(m -> m.verification().login().tooManyWrongCodes(0).with("seconds", m.any("seconds")));

		// Proxy A still knows her password was right, so nothing is left to ask her.
		alice.journey().attemptAgain()
				.kickedWith(m -> m.verification().login().tooManyWrongCodes(0).with("seconds", m.any("seconds")));
	}

	private static void disabling(Journey journey) {
		journey.command("2fa disable totp").sees(m -> m.verification().method().confirmDisable(Authenticator.NAME));
	}

	private static void wrongCode(Journey journey, Authenticator app) {
		journey.command("2fa confirm " + app.wrongCode()).sees(m -> m.verification().invalidCode());
	}

	private static Journey loggedIn(Journey joined, Authenticator app) {
		return codePrompt(joined).command("2fa confirm " + app.nextCode()).on(LOBBY);
	}

	private static Journey codePrompt(Journey joined) {
		return joined.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code());
	}

	/**
	 * Registers Alice through proxy A, logs her in and enrolls an authenticator app; she leaves afterwards.
	 */
	private static Enrolled enrolled(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		alice.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"), Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME))
				.leave();
		return new Enrolled(alice, app);
	}

	private record Enrolled(Journey journey, Authenticator app) {
	}
}
