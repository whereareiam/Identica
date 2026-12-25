package me.whereareiam.identica.testing.dialogs;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;

/**
 * The dialogs addon asks a player on the loading screen on Velocity, before they enter any server: Identica holds
 * them on the proxy until they are in, and then sends them straight to where their journey completes.
 */
@Tag("dialogs")
class LoadingScreenTest {
	private static final String PASSWORD = "Secret-123";
	/**
	 * Longer than Velocity's read timeout of 30 seconds, which closes a connection whose client sends nothing.
	 */
	private static final Duration PAST_THE_READ_TIMEOUT = Duration.ofSeconds(35);
	private static final Duration REGISTRATION_TTL = Duration.ofSeconds(10);

	/**
	 * Alice registers and later logs in on the loading screen, stays connected there while she takes her time, and
	 * never sees the authentication server or Identica's chat prompts.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void registersAndLogsInOnTheLoadingScreen(ScenarioContext anvil) {
		Journey alice = Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.staysHeld(PAST_THE_READ_TIMEOUT)
				.presses("submit", Map.of("password", PASSWORD))
				.seesDialog("credential/repeat-password")
				.onLoadingScreen()
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.doesNotSee(m -> m.credential().registration().prompt())
				.sees(m -> m.credential().completion().registration().message(m.player()))
				.hasNoDialog()
				.neverJoins(AUTH);

		alice.leave()
				.attemptAgain()
				.seesDialog("credential/login")
				.onLoadingScreen()
				.presses("submit", Map.of("password", "wrong-password"))
				.seesDialog("credential/login")
				.onLoadingScreen()
				.dialogShowsError("login.invalid")
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.doesNotSee(m -> m.credential().login().prompt())
				.hasNoDialog()
				.neverJoins(AUTH);
	}

	/**
	 * Alice repeats her password wrongly on the loading screen: the registration dialog comes back there with its
	 * text for differing passwords, and she registers with a new password and its repetition.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void registersAfterRepeatingThePasswordWronglyOnTheLoadingScreen(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("submit", Map.of("password", PASSWORD))
				.seesDialog("credential/repeat-password")
				.presses("submit", Map.of("password", "Other-456"))
				.seesDialog("credential/register")
				.onLoadingScreen()
				.dialogShowsError("repeat.mismatch")
				.presses("submit", Map.of("password", PASSWORD))
				.seesDialog("credential/repeat-password")
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()))
				.neverJoins(AUTH);
	}

	/**
	 * Alice does not answer: once her registration expires, the proxy disconnects her from the loading screen.
	 */
	@Test
	@Identica(
			providers = Provider.CREDENTIAL,
			addons = Addon.DIALOGS,
			configure = ShortRegistration.class
	)
	void disconnectsAPlayerWhoseRegistrationExpires(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.kickedWith(m -> m.scenarios().expired(PipelineType.REGISTRATION))
				.neverJoins(AUTH)
				.neverJoins(LOBBY);
	}

	/**
	 * No dialog asks for a new password: the proxy lets Alice go to the authentication server, where she is
	 * asked in chat, and the next step's dialog is shown there.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void sendsAPlayerToTheAuthenticationServerForAStepWithoutADialog(ScenarioContext anvil) {
		ProxyConfiguration.deleteGenerated(anvil, Addon.DIALOGS, "dialogs/credential/register.yml");
		Administrator.at(anvil, PROXY).reloads();

		Journey.offline(anvil, "Alice").attempt()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.command("pass " + PASSWORD)
				.seesDialog("credential/repeat-password")
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.hasNoDialog();
	}

	/**
	 * Alice switches to chat on the loading screen, which shows none: she goes on to the authentication server and
	 * is asked there once.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void sendsAPlayerWhoSwitchesToChatToTheAuthenticationServer(ScenarioContext anvil) {
		ChatButton.addTo(anvil, "credential/register");

		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("chat")
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.doesNotSee(m -> m.credential().registration().prompt())
				.register(PASSWORD)
				.on(LOBBY);
	}

	/**
	 * No dialog asks Alice to repeat her password: after the first dialog she goes on from the loading screen to the
	 * authentication server and is asked there once.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void asksOnceInChatForALaterStepWithoutADialog(ScenarioContext anvil) {
		ProxyConfiguration.deleteGenerated(anvil, Addon.DIALOGS, "dialogs/credential/repeat-password.yml");
		Administrator.at(anvil, PROXY).reloads();

		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("submit", Map.of("password", PASSWORD))
				.on(AUTH)
				.sees(m -> m.credential().registration().repeatPrompt())
				.doesNotSee(m -> m.credential().registration().repeatPrompt())
				.command("passconfirm " + PASSWORD)
				.on(LOBBY);
	}

	/**
	 * Alice presses Leave on the loading screen: the proxy disconnects her with the button's text.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void leavesTheLoadingScreenThroughTheLeaveButton(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("leave")
				.kickedWith(m -> m.dialogs().left())
				.neverJoins(AUTH)
				.neverJoins(LOBBY);
	}

	private static final class ShortRegistration implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.engine().getScenarios().getRegistration().setPipelineTtl(REGISTRATION_TTL);
		}
	}
}
