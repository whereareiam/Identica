package me.whereareiam.identica.testing.dialogs;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Platform;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;

/**
 * The dialogs addon asks a player on the loading screen on BungeeCord: Identica holds them in the configuration of
 * the first server BungeeCord connects them to, BungeeCord's own dialog API shows them the dialogs there, and the
 * clicks of their buttons reach the addon.
 */
@Tag("dialogs")
class BungeeCordLoadingScreenTest {
	private static final String PASSWORD = "Secret-123";

	/**
	 * Alice registers and later logs in on the loading screen and never sees the authentication server.
	 */
	@Test
	@Identica(
			platform = Platform.BUNGEECORD,
			providers = Provider.CREDENTIAL,
			addons = Addon.DIALOGS
	)
	void registersAndLogsInOnTheLoadingScreen(ScenarioContext anvil) {
		Journey alice = Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("submit", Map.of("password", PASSWORD))
				.seesDialog("credential/repeat-password")
				.onLoadingScreen()
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.sees(m -> m.credential().completion().registration().message(m.player()))
				.hasNoDialog()
				.neverJoins(AUTH);

		alice.leave()
				.attemptAgain()
				.seesDialog("credential/login")
				.onLoadingScreen()
				.presses("submit", Map.of("password", "wrong-password"))
				.seesDialog("credential/login")
				.dialogShowsError("login.invalid")
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.hasNoDialog()
				.neverJoins(AUTH);
	}

	/**
	 * Alice switches to chat on the loading screen, which shows none: she goes on to the authentication server and
	 * is asked there once.
	 */
	@Test
	@Identica(
			platform = Platform.BUNGEECORD,
			providers = Provider.CREDENTIAL,
			addons = Addon.DIALOGS
	)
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
	@Identica(
			platform = Platform.BUNGEECORD,
			providers = Provider.CREDENTIAL,
			addons = Addon.DIALOGS
	)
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
	@Identica(
			platform = Platform.BUNGEECORD,
			providers = Provider.CREDENTIAL,
			addons = Addon.DIALOGS
	)
	void leavesTheLoadingScreenThroughTheLeaveButton(ScenarioContext anvil) {
		Journey.offline(anvil, "Alice").joinsHeld()
				.seesDialog("credential/register")
				.onLoadingScreen()
				.presses("leave")
				.kickedWith(m -> m.dialogs().left());
	}
}
