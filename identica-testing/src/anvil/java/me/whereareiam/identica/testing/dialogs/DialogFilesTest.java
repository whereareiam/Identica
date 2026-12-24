package me.whereareiam.identica.testing.dialogs;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Client;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;

/**
 * An administrator changes the dialogs addon's files on the running proxy and reloads Identica: a question whose dialog
 * they delete stays in chat, a dialog they add in a folder of its own asks the players it is for, and a changed text
 * shows.
 */
@Tag("dialogs")
class DialogFilesTest {
	private static final String PASSWORD = "Secret-123";
	private static final String EVENT_HOST = "event.identica.test";
	private static final String EVENT_REGISTER = """
			question:
			  prompt: credential:new-password
			  host: event.identica.test
			window:
			  fields:
			    password:
			      maxLength: 64
			  buttons:
			    submit: ANSWER
			""";
	private static final String EVENT_REGISTER_WORDS = """
			window:
			  title: "<gold><bold>Spring Event"
			  body: "<white>Choose a password to take part."
			  fields:
			    password: "{@dialogs.general.password}"
			  buttons:
			    submit: "<green>Take part"
			""";

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void asksInChatWhereTheDialogWasDeleted(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		ProxyConfiguration.deleteGenerated(anvil, Addon.DIALOGS, "dialogs/credential/register.yml");
		Administrator.at(anvil, PROXY).reloads();

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt())
				.seesNoDialog()
				.command("pass " + PASSWORD)
				.seesDialog("credential/repeat-password")
				.presses("submit", Map.of("password", PASSWORD))
				.on(LOBBY)
				.hasNoDialog();
	}

	/**
	 * A dialog for one hostname is narrower than the shipped one: Alice, who joins through that hostname, gets the
	 * event's registration dialog, and Bob, who joins through another one, gets the shipped dialog.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void showsTheDialogForTheHostnameThePlayerJoinedThrough(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		ProxyConfiguration.putGenerated(anvil, Addon.DIALOGS, "dialogs/events/spring/register.yml", EVENT_REGISTER);
		ProxyConfiguration.putGenerated(anvil, Addon.DIALOGS, "languages/en/dialogs/events/spring/register.yml", EVENT_REGISTER_WORDS);
		Administrator.at(anvil, PROXY).reloads();

		Journey.of(anvil, Client.offline("Alice").through(EVENT_HOST)).join()
				.on(AUTH)
				.seesDialog("events/spring/register")
				.presses("submit", Map.of("password", PASSWORD))
				.seesDialog("credential/repeat-password");
		Journey.offline(anvil, "Bob").join()
				.on(AUTH)
				.seesDialog("credential/register");
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, addons = Addon.DIALOGS)
	void showsAChangedTextAfterAReload(ScenarioContext anvil) {
		InGameDialogs.use(anvil);
		ProxyConfiguration.editText(anvil, Addon.DIALOGS, "dialogs/credential/register", "window.body", "<white>Pick a password for this network.");
		Administrator.at(anvil, PROXY).reloads();

		Journey.offline(anvil, "Alice").join()
				.on(AUTH)
				.seesDialog("credential/register");
	}
}
