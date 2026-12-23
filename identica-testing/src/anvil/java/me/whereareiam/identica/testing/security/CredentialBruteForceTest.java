package me.whereareiam.identica.testing.security;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.provider.credential.config.CredentialSettings;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * A player with a Credential account types wrong passwords on a network whose brute-force sentinel allows three
 * attempts, warns from the second one and then locks the account out for a short while.
 */
@Tag("account")
class CredentialBruteForceTest {
	private static final String PASSWORD = "Secret-123";
	private static final String WRONG = "Wrong-456";
	private static final Duration LOCKOUT = Duration.ofSeconds(15);

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = ThreeAttempts.class)
	void warnsWithTheRemainingAttemptsBeforeTheLockout(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(WRONG)
				.sees(m -> m.credential().login().invalid())
				.doesNotSee(m -> m.credential().login().attemptsRemaining(0).with("remaining", m.any("remaining")))
				.login(WRONG)
				.sees(m -> m.credential().login().invalid())
				.sees(m -> m.credential().login().attemptsRemaining(1))
				.remainsOn(AUTH);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = ThreeAttempts.class)
	void refusesAPlayerWhoReturnsDuringTheLockout(ScenarioContext anvil) {
		lockedOut(anvil).attemptAgain()
				.kickedWith(m -> m.credential().login().attemptsExceeded(0).with("seconds", m.any("seconds")));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = ThreeAttempts.class)
	void acceptsTheRightPasswordOnceTheLockoutHasPassed(ScenarioContext anvil) {
		lockedOut(anvil).waits(LOCKOUT)
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * With the lockout turned off, wrong passwords never lock the account: the player keeps their connection and the
	 * right password still logs them in.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = NoLockout.class)
	void neverLocksOutWithTheLockoutTurnedOff(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey alice = Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
		for (int attempt = 0; attempt < 5; attempt++)
			alice.login(WRONG)
					.sees(m -> m.credential().login().invalid());

		alice.remainsOn(AUTH)
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * Uses up every attempt. The proxy disconnects the player on the last one; the reason it gives is checked by
	 * {@code CredentialReturningJoinTest#locksTheAccountOutWithTheConfiguredMessageAfterTheLastAllowedWrongPassword}.
	 */
	private static Journey lockedOut(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey alice = Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
		for (int attempt = 0; attempt < 3; attempt++)
			alice.login(WRONG);

		return alice.disconnected();
	}

	private static final class ThreeAttempts implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			CredentialSettings.Scenario.Authentication.Bruteforce bruteforce = proxy.credential().getScenario().getAuthentication().getBruteforce();
			bruteforce.setMaxAttempts(3);
			bruteforce.getLockout().setDuration(LOCKOUT);
			bruteforce.getWarning().setThresholdPercentage(50);
		}
	}

	private static final class NoLockout implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			new ThreeAttempts().accept(proxy);
			proxy.credential().getScenario().getAuthentication().getBruteforce().getLockout().setEnabled(false);
		}
	}
}
