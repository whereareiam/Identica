package me.whereareiam.identica.adapter.command.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;

/**
 * The texts of {@code /identica migration}.
 */
public interface MigrationCommandMessages {
	@Default({
			" ",
			" <green><bold>Identica</bold>",
			" ",
			"  <white>Provider links for <aqua>{target}</aqua>:</white>",
			"{links}",
			" "
	})
	Message list(String target, Value links);

	@Default("  <dark_gray>▪</dark_gray> <white>{provider}</white> <gray>({providerId})</gray>")
	Message link(String provider, String providerId);

	@Default("  <dark_gray>▪</dark_gray> <white>{provider}</white> <gray>({providerId})</gray> <green>primary</green>")
	Message primaryLink(String provider, String providerId);

	@Default("  <dark_gray>▪</dark_gray> <white>{providerId}</white>")
	Message unloadedLink(String providerId);

	@Default("{@messages.prefix}<white>No provider links found for <gray>{target}</gray>.</white>")
	Message noLinks(String target);

	@Default("{@messages.prefix}<white><gold>{provider}</gold> is not linked for <gray>{target}</gray>.</white>")
	Message notLinked(String provider, String target);

	@Default("{@messages.prefix}<white>Migration already pending for <gray>{target}</gray>.</white>")
	Message pendingExists(String target);

	@Default("{@messages.prefix}<white>Migration started for <gray>{target}</gray> to <gold>{provider}</gold>.</white>")
	Message started(String target, String provider);

	@Default("{@messages.prefix}<white><gold>{provider}</gold> does not support migration.</white>")
	Message providerUnsupported(String provider);

	@Default("{@messages.prefix}<white><gold>{provider}</gold> is currently unavailable for migration.</white>")
	Message providerUnavailable(String provider);

	@Default("{@messages.prefix}<white>Migration cancelled for <gray>{target}</gray>.</white>")
	Message cancelled(String target);

	@Default("{@messages.prefix}<white>No pending migration for <gray>{target}</gray>.</white>")
	Message noPending(String target);

	@Default("{@messages.prefix}<white>Primary provider set to <gold>{provider}</gold> for <gray>{target}</gray>.</white>")
	Message primarySet(String provider, String target);

	@Default("{@messages.prefix}<white><gold>{provider}</gold> is already primary for <gray>{target}</gray>.</white>")
	Message alreadyPrimary(String provider, String target);

	@Default("{@messages.prefix}<white>Dropped <gold>{provider}</gold> for <gray>{target}</gray>.</white>")
	Message dropped(String provider, String target);

	@Default("{@messages.prefix}<white>Cannot drop primary provider. Change primary first.</white>")
	Message primaryDropDenied();

	@Default("{@messages.prefix}<white>Cannot drop the only provider link.</white>")
	Message lastDropDenied();
}
