package me.whereareiam.identica.testing.cluster;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.IdenticaCluster;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH_B;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_A;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY_B;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An authenticator code is accepted once on the whole network, with or without Redis: a code used through one
 * proxy is refused through the other, and of a code typed through both at once only one is accepted.
 */
class SharedAuthenticatorCodeTest {
	private static final int INVALID = 0;
	private static final int ACCEPTED = 1;
	private static final int ENDED = 2;
	private static final String PASSWORD = "Secret-123";

	@Test
	@IdenticaCluster(configure = Authenticator.ShortPeriod.class)
	void refusesThroughOneProxyACodeUsedThroughTheOther(ScenarioContext anvil) {
		refusesACodeUsedThroughTheOtherProxy(anvil);
	}

	@Test
	@IdenticaCluster(replication = false, configure = Authenticator.ShortPeriod.class)
	void refusesThroughOneProxyACodeUsedThroughTheOtherWhenTheProxiesOnlyShareTheDatabase(ScenarioContext anvil) {
		refusesACodeUsedThroughTheOtherProxy(anvil);
	}

	/**
	 * Redis carries Alice's login from proxy A to proxy B: B knows she already typed her password and asks for
	 * the code right away.
	 */
	@Test
	@IdenticaCluster(ownStepServers = true, configure = Authenticator.ShortPeriod.class)
	void acceptsACodeTypedThroughBothProxiesAtOnceOnlyOnce(ScenarioContext anvil) {
		// The proxy that lets her in tells the other one, which disconnects a login that still waits for a code.
		acceptsACodeTypedThroughBothProxiesOnce(
				anvil,
				joined -> joined.on(AUTH_B).sees(m -> m.credential().verification().code()),
				(loser, stepServer) -> loser.remainsOnOrIsKickedWith(stepServer, m -> m.sessions().concurrentLogin())
		);
	}

	@Test
	@IdenticaCluster(replication = false, ownStepServers = true, configure = Authenticator.ShortPeriod.class)
	void acceptsACodeTypedThroughBothProxiesAtOnceOnlyOnceWhenTheProxiesOnlyShareTheDatabase(ScenarioContext anvil) {
		acceptsACodeTypedThroughBothProxiesOnce(anvil, joined -> verificationPrompt(joined, AUTH_B), Journey::remainsOn);
	}

	private static void refusesACodeUsedThroughTheOtherProxy(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		verificationPrompt(Journey.offline(anvil, "Alice", PROXY_B).join())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()))
				.leave();

		verificationPrompt(alice.journey().rejoin())
				.command("2fa confirm " + alice.app().usedCode())
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * Alice waits at the authenticator prompt of both proxies and types the same code into both. Neither connection
	 * holds a session yet, so only the code decides who gets in. Each proxy has its own step server: on a shared
	 * one her second connection would push the first one off it.
	 *
	 * @param toTheCodePromptOfB brings the connection that proxy B just accepted to its authenticator prompt
	 * @param refused            what becomes of a connection on its step server once its code was refused as invalid
	 */
	private static void acceptsACodeTypedThroughBothProxiesOnce(
			ScenarioContext anvil,
			UnaryOperator<Journey> toTheCodePromptOfB,
			BiConsumer<Journey, String> refused
	) {
		Enrolled alice = enrolled(anvil);
		Journey throughA = verificationPrompt(alice.journey().rejoin(), AUTH);
		Journey throughB = toTheCodePromptOfB.apply(Journey.offline(anvil, "Alice", PROXY_B).join());

		String code = alice.app().nextCode();
		throughA.command("2fa confirm " + code);
		throughB.command("2fa confirm " + code);

		int throughAOutcome = outcome(throughA);
		int throughBOutcome = outcome(throughB);
		assertTrue((throughAOutcome == ACCEPTED) ^ (throughBOutcome == ACCEPTED),
				"exactly one proxy must accept the code (A " + throughAOutcome + ", B " + throughBOutcome + ")");
		if (throughAOutcome == ACCEPTED) {
			throughA.on(LOBBY);
			lost(throughB, throughBOutcome, AUTH_B, refused);
			return;
		}

		throughB.on(LOBBY);
		lost(throughA, throughAOutcome, AUTH, refused);
	}

	/**
	 * Expects that the connection whose code was not accepted got in nowhere.
	 */
	private static void lost(Journey loser, int outcome, String stepServer, BiConsumer<Journey, String> refused) {
		if (outcome == INVALID) refused.accept(loser, stepServer);
		if (outcome == ENDED) loser.remainsOn(stepServer);
	}

	/**
	 * Returns what the proxy did with the code Alice typed: it let her in, answered that the code is invalid,
	 * answered that nothing waits for a code, or, when the other proxy changed her login while this one was writing
	 * it, disconnected her to reconnect. Which of the last three the losing proxy does depends on when it handles the
	 * code: before the winning proxy ended the login, while it ended it, or after. With Redis both connections
	 * share one login, so once the winning proxy ended it the losing one finds nothing waiting for a code; and the
	 * winning proxy tells the losing one, which disconnects her there when her login still waits, even before she
	 * reads the answer to the code.
	 */
	private static int outcome(Journey journey) {
		return journey.seesAnyOfOrIsKickedWith(
				List.of(m -> m.sessions().concurrentChange(), m -> m.sessions().concurrentLogin()),
				m -> m.verification().invalidCode(),
				m -> m.credential().completion().authentication().message(m.player()),
				m -> m.verification().noPending()
		);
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
		return verificationPrompt(joined, AUTH);
	}

	/**
	 * Expects the password prompt on the step server of the proxy that just accepted the connection and types the
	 * password, which brings Alice to the authenticator prompt.
	 */
	private static Journey verificationPrompt(Journey joined, String stepServer) {
		return joined.on(stepServer)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code());
	}

	private record Enrolled(Journey journey, Authenticator app) {
	}
}
