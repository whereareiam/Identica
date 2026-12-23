package me.whereareiam.identica.addon.social.config.defaults;

import me.whereareiam.identica.model.CommandDefinition;
import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.social.config.SocialCommands;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shipped names, permissions and descriptions of the addon's commands.
 */
public class SocialCommandsDefaults implements DefaultsProvider<SocialCommands> {
	@Override
	public SocialCommands supply(SocialCommands document) {
		Map<String, CommandDefinition> commands = new LinkedHashMap<>();
		commands.put("social-link", command("link", "Link your account")
				.usage("{alias} [platform]")
				.arguments(Map.of("platform", "Where to link it"))
				.build());
		commands.put("social-link-confirm", hidden("link confirm", "Link the account to the shown member"));
		commands.put("social-link-cancel", hidden("link cancel", "Do not link the account"));
		commands.put("social-link-remove", command("link remove", "Remove the link").build());
		commands.put("social-link-remove-confirm", command("link remove confirm", "Confirm removing the link")
				.usage("{alias} [code]")
				.arguments(Map.of("code", "Your verification code, if you use one"))
				.hide(true)
				.build());
		commands.put("social-link-remove-cancel", hidden("link remove cancel", "Keep the link"));
		commands.put("social-confirmation-off", hidden("link confirmation off", "Stop confirming logins"));
		commands.put("social-confirmation-cancel", hidden("link confirmation cancel", "Change nothing"));
		commands.put("social-reset-password", command("resetpassword", "Choose a new password with a code")
				.usage("{alias} <code> <password> [recovery]")
				.arguments(Map.of("code", "The code you were given", "password", "New password", "recovery", "Recovery code"))
				.build());
		commands.put("social-admin-unlink", staff("identica admin social unlink", "Remove a player's link"));
		commands.put("social-admin-unblock", staff("identica admin social unblock", "Unblock a player who blocked their account"));

		document.setCommands(commands);
		return document;
	}

	private static CommandDefinition.CommandDefinitionBuilder command(String alias, String description) {
		return CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of(alias))
				.permission("")
				.description(description)
				.usage("{alias}");
	}

	private static CommandDefinition hidden(String alias, String description) {
		return command(alias, description).hide(true).build();
	}

	private static CommandDefinition staff(String alias, String description) {
		return command(alias, description)
				.permission("identica.admin.social")
				.usage("{alias} <player>")
				.arguments(Map.of("player", "Name or id"))
				.build();
	}
}
