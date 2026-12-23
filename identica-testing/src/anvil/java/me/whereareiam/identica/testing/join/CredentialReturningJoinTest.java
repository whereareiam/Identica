package me.whereareiam.identica.testing.join;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.session.SessionConcurrencyPolicy;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;

/**
 * An offline player with a Credential account joins a network whose only provider is Credential.
 */
@Tag("join")
class CredentialReturningJoinTest {
	private static final String PASSWORD = "Secret-123";
	/** Wrong passwords Credential's brute-force sentinel allows by default before it locks the account out. */
	private static final int ALLOWED_ATTEMPTS = 5;

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInWithThePasswordWhenAsked(ScenarioContext anvil) {
		logsIn(anvil);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInWithThePasswordWhenPickedAutomatically(ScenarioContext anvil) {
		logsIn(anvil);
	}

	/**
	 * The login waits for the password before Alice reaches a server, and her journey resumes there: she is asked once.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void asksForThePasswordOnce(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.doesNotSee(m -> m.credential().login().prompt());
	}

	/**
	 * Alice types her password as soon as the proxy accepts her, while the run that shows the prompt may still hold
	 * her journey. The password waits for that run instead of finding nothing pending.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInWithAPasswordTypedBeforeThePrompt(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey.offline(anvil, "Alice").join()
				.login(PASSWORD)
				.doesNotSee(m -> m.credential().login().noPending())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void refusesAWrongPasswordAndAcceptsTheRightOne(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login("Wrong-456")
				.sees(m -> m.credential().login().invalid())
				.remainsOn(AUTH)
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void locksTheAccountOutWithTheConfiguredMessageAfterTheLastAllowedWrongPassword(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey alice = Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
		for (int attempt = 1; attempt < ALLOWED_ATTEMPTS; attempt++)
			alice.login("Wrong-456").sees(m -> m.credential().login().invalid());

		alice.login("Wrong-456").kickedWith(m -> m.credential().login().attemptsExceeded(0).with("seconds", m.any("seconds")));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void asksForThePasswordAgainAfterAReconnect(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt());
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = RejectNewSessions.class)
	void closesTheSessionOnLeavingSoAReconnectLogsInWhileNewSessionsAreRejected(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
		Administrator.at(anvil, PROXY).findsSessionOf("Alice");

		alice.leave();
		Administrator.at(anvil, PROXY).findsNoSessionOf("Alice");

		alice.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInToAnAccountAnAdministratorRegisteredWhenAsked(ScenarioContext anvil) {
		logsInToAnAdministratorRegisteredAccount(anvil);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInToAnAccountAnAdministratorRegisteredWhenPickedAutomatically(ScenarioContext anvil) {
		logsInToAnAdministratorRegisteredAccount(anvil);
	}

	private void logsInToAnAdministratorRegisteredAccount(ScenarioContext anvil) {
		Accounts.credentialByAdmin(anvil, "Alice", PASSWORD);

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	private void logsIn(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	/**
	 * Refuses a session while the account already has one, so a reconnect only logs in when leaving closed the
	 * earlier session.
	 */
	private static final class RejectNewSessions implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.settings().getSessions().setConcurrencyPolicy(SessionConcurrencyPolicy.REJECT_NEW);
		}
	}
}
