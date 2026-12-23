package me.whereareiam.identica.testing.cluster;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.feature.sentinel.model.SentinelPolicy;
import me.whereareiam.identica.testing.environment.IdenticaCluster;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.journey.Client;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH_B;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_A;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_B;

/**
 * A player logs in through proxy A while another client with her username connects through proxy B. The proxies
 * replicate, so B knows the username is being logged in: a client from another address is refused until her login
 * has ended, and her own client from the same address continues where she is.
 */
class UsernameHoldTest {
	private static final String PASSWORD = "Secret-123";
	private static final String ELSEWHERE = "127.0.0.2";
	private static final int HELD_ATTEMPTS = 2;
	private static final Duration HEARTBEAT_TIMEOUT = Duration.ofSeconds(10);

	@Test
	@IdenticaCluster
	void refusesAnotherAddressWhileThePlayerTypesHerPassword(ScenarioContext anvil) {
		Journey owner = Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());

		elsewhereThroughProxyB(anvil, "Alice").kickedWith(m -> m.username().held());

		owner.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@IdenticaCluster(configure = Authenticator.ShortPeriod.class)
	void refusesAnotherAddressWhileThePlayerTypesHerAuthenticatorCode(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		Journey owner = verificationPrompt(alice.journey().rejoin());

		elsewhereThroughProxyB(anvil, "Alice").kickedWith(m -> m.username().held());

		owner.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@IdenticaCluster
	void refusesAnotherAddressWhileThePlayerConfirmsHerNewPassword(ScenarioContext anvil) {
		Journey owner = registrationPrompt(Journey.offline(anvil, "Bob", PROXY_A).join())
				.command("pass " + PASSWORD)
				.sees(m -> m.credential().registration().repeatPrompt());

		elsewhereThroughProxyB(anvil, "Bob").kickedWith(m -> m.username().held());

		owner.command("passconfirm " + PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()));
	}

	@Test
	@IdenticaCluster(configure = Authenticator.ShortPeriod.class)
	void continuesThroughTheOtherProxyFromTheSameAddress(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		verificationPrompt(alice.journey().rejoin()).leave();

		Journey.offline(anvil, "Alice", PROXY_B).join()
				.on(AUTH)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * Two clients from one address log in at once, one through each proxy. The first to log in wins, and the other
	 * one is disconnected. Each proxy has its own step server: on a shared one the second client would push the
	 * first one off it.
	 */
	@Test
	@IdenticaCluster(ownStepServers = true)
	void disconnectsTheOtherClientOnceOneLogsIn(ScenarioContext anvil) {
		Journey first = Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
		Journey second = Journey.offline(anvil, "Alice", PROXY_B).join()
				.on(AUTH_B)
				.sees(m -> m.credential().login().prompt());

		second.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));

		first.kickedWith(m -> m.sessions().concurrentLogin());
		second.remainsOn(LOBBY);
	}

	@Test
	@IdenticaCluster
	void letsAnotherAddressInOnceThePlayerLoggedIn(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.leave();

		Journey.of(anvil, Client.offline("Alice").at(PROXY_B).from(ELSEWHERE)).join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
	}

	/**
	 * A proxy that crashes cannot give up the holds of its logins. They expire with its heartbeat timeout, long
	 * before the login would have timed out: another address is refused right after the crash and let in once the
	 * timeout has passed.
	 */
	@Test
	@IdenticaCluster(configure = ShortHeartbeat.class)
	void letsAnotherAddressInOnceACrashedProxysHoldExpired(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());

		anvil.processes().kill(PROXY_A);

		elsewhereThroughProxyB(anvil, "Alice")
				.kickedWith(m -> m.username().held())
				.waits(HEARTBEAT_TIMEOUT.plusSeconds(2))
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
	}

	@Test
	@IdenticaCluster(configure = FewContestedAttempts.class)
	void locksOutAnAddressThatKeepsTryingHeldUsernames(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD, PROXY_A).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());

		Journey impostor = elsewhereThroughProxyB(anvil, "Alice")
				.kickedWith(m -> m.username().held());
		for (int attempt = 1; attempt < HELD_ATTEMPTS; attempt++)
			impostor.attemptAgain().kickedWith(m -> m.username().held());

		Journey.of(anvil, Client.offline("Carol").at(PROXY_B).from(ELSEWHERE)).attempt()
				.kickedWith(m -> m.sentinel().contestedConnection(0).with("seconds", m.any("seconds")));
	}

	private static Journey elsewhereThroughProxyB(ScenarioContext anvil, String username) {
		return Journey.of(anvil, Client.offline(username).at(PROXY_B).from(ELSEWHERE)).attempt();
	}

	/**
	 * Expects a connection that was just accepted to be asked for a new password, choosing Credential first when the
	 * network asks which provider to register with.
	 */
	private static Journey registrationPrompt(Journey joined) {
		joined.on(AUTH);
		int asked = joined.seesAnyOf(
				m -> m.providerChoice().choice(m.anyValue("options")),
				m -> m.credential().registration().prompt());
		if (asked == 0)
			joined.enroll(Provider.CREDENTIAL).sees(m -> m.credential().registration().prompt());

		return joined;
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

	/**
	 * Expects the password prompt of a connection that was just accepted and types the password, which brings
	 * Alice to the authenticator prompt.
	 */
	private static Journey verificationPrompt(Journey joined) {
		return joined.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code());
	}

	private record Enrolled(Journey journey, Authenticator app) {
	}

	private static final class ShortHeartbeat implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.replication().setHeartbeatTimeout(HEARTBEAT_TIMEOUT);
		}
	}

	private static final class FewContestedAttempts implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			SentinelPolicy policy = proxy.sentinel().getSentinels().getContestedConnection();
			policy.setMaxAttempts(HELD_ATTEMPTS);
			policy.getLockout().setDuration(Duration.ofMinutes(5));
		}
	}
}
