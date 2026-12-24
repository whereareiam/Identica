package me.whereareiam.identica.testing.dialogs;

import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;

/**
 * Replaces the Leave button of shipped dialogs with one that switches to chat, named {@code chat}, as an administrator
 * does, since the shipped dialogs have none, and reloads Identica so the addon reads them.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ChatButton {
	/**
	 * Adds the button to dialogs of the running proxy and reloads.
	 *
	 * @param anvil running network
	 * @param dialogs IDs of the dialogs, the paths of their files
	 */
	static void addTo(ScenarioContext anvil, String... dialogs) {
		for (String dialog : dialogs) {
			ProxyConfiguration.editGenerated(anvil, Addon.DIALOGS, "dialogs/" + dialog + ".yml", ObjectNode.class, file -> {
				ObjectNode buttons = file.withObject("/window/buttons");
				buttons.remove("leave");
				buttons.put("chat", "CHAT");
			});
			ProxyConfiguration.editText(anvil, Addon.DIALOGS, "dialogs/" + dialog, "window.buttons.chat", "<gray>Use chat instead");
		}

		Administrator.at(anvil, PROXY).reloads();
	}
}
