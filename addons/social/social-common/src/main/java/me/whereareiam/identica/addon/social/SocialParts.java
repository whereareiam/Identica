package me.whereareiam.identica.addon.social;

import lombok.Getter;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.social.config.SocialFiles;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.AttemptEntity;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.SocialSchema;
import me.whereareiam.identica.addon.social.guard.Attempts;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import me.whereareiam.identica.database.DatabaseService;
import me.whereareiam.identica.database.schema.SchemaInstaller;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.logging.LoggingHelper;
import me.whereareiam.identica.model.config.Replication;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.time.InstantSource;

/**
 * What every part of the addon works with.
 */
@Getter
final class SocialParts {
	private final IdenticaAPI identica;
	private final InstantSource clock = InstantSource.system();
	private final LoggingHelper logger;
	private final SocialFiles files;
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final CommandButtons buttons;
	private final OnlinePlayers players;
	private final AccountNames names;
	private final LinkStore links;
	private final Attempts attempts;
	private final NetworkNews news;
	private final Platforms platforms;
	private final ConfirmationState confirmation;

	SocialParts(@NotNull IdenticaAPI identica, @NotNull Path folder, @NotNull Runnable reloaded) {
		this.identica = identica;
		service(SchemaInstaller.class).install(new SocialSchema());

		logger = service(LoggingHelper.class);
		files = new SocialFiles(identica.getConfigura(), folder, reloaded);
		buttons = new CommandButtons(identica.getCommandService());
		players = new OnlinePlayers(identica.getIdentityService(), identica.getPendingScenarioService());
		names = new AccountNames(identica.getAccountService());
		links = new LinkStore(access(LinkEntity.class));
		attempts = new Attempts(access(AttemptEntity.class), clock);
		confirmation = new ConfirmationState(service(VerificationService.class));

		platforms = new Platforms(() -> service(Replication.class).getServerId(), clock, logger);
		news = new NetworkNews(platforms, clock);
	}

	@NotNull SocialSettings settings() {
		return files.settings();
	}

	<T> @NotNull EntityAccess<T> access(@NotNull Class<T> entity) {
		return service(DatabaseService.class).access(entity);
	}

	<T> @NotNull T service(@NotNull Class<T> type) {
		return identica.findService(type).orElseThrow(() -> new IllegalStateException("Identica offers no " + type.getSimpleName()));
	}
}
