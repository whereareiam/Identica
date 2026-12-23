package me.whereareiam.identica.addon.social.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.identica.model.CommandDefinition;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The addon's {@code commands} file.
 */
@Getter
@Setter
@NoArgsConstructor
public class SocialCommands {
	private Map<String, CommandDefinition> commands = new LinkedHashMap<>();
}
