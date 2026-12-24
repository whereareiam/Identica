package me.whereareiam.identica.common.text;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import me.whereareiam.commandant.message.CommandantMessages;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.lifecycle.IdenticaReloadedEvent;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.lifecycle.RuntimeLifecycle;
import me.whereareiam.identica.lifecycle.StartupPhase;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.config.Settings;
import me.whereareiam.identica.text.IdenticaMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.exception.DisplayFileException;
import me.whereareiam.keystone.platform.LanguageOptions;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.catalog.Catalog;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Holds Identica's Semantica, the texts of core, of Commandant and of each owner, and the one messenger over it. A
 * reload reads the language and display files again; the language settings are read each time a text is sent, so the
 * messenger, the kinds of parts addons added to it and the texts that wait in it stay. The files are first read when
 * Identica starts, once the configuration migrations have run, and are not watched: like every other file of Identica,
 * a changed one takes effect with a reload, so an administrator never puts a half-edited file in front of players.
 */
@Singleton
public class DefaultTextService implements TextService, RuntimeLifecycle, EventListener {
	private static final String CORE = "identica";
	private static final String COMMANDANT = "commandant";
	private static final String LANGUAGES = "languages";
	private static final String DISPLAY = "display.yml";
	/** Every tag, those that act included: only an administrator writes the files, and values are never read as tags. */
	private static final TagPolicy TAGS = TagPolicy.of(TagPolicy.Group.values());
	private static final Recipient CONNECTING = new ConnectingRecipient();

	private final Provider<Configura> configura;
	private final Path dataPath;
	private final Provider<Settings> settings;
	private final Semantica semantica;
	private final Messenger<Actor, Component> messenger;
	/** In the order they were added, which a reload keeps: the file added last wins a text several of them list. */
	private final Map<String, Path> displays = Collections.synchronizedMap(new LinkedHashMap<>());

	@Inject
	public DefaultTextService(
			@NotNull Provider<Configura> configura,
			@Named("dataPath") @NotNull Path dataPath,
			@NotNull Provider<Settings> settings,
			@NotNull MessengerFactory messengers,
			@NotNull ClientWorlds worlds,
			@NotNull EventManager eventManager
	) {
		this.configura = configura;
		this.dataPath = dataPath;
		this.settings = settings;
		this.semantica = Semantica.builder()
				.syntax(new IcuSyntax())
				.defaultLocale(Locale.ENGLISH)
				.issues(issue -> Logger.warn("Texts: %s", issue))
				.watch(false)
				.build();
		this.messenger = messengers.create(semantica, TAGS, this::languages, actor -> new ActorRecipient(actor, worlds));

		eventManager.register(this);
	}

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CONFIGURATION;
	}

	/**
	 * Adds the texts of Commandant, whose files lie among core's, and those of core.
	 */
	@Override
	public void initialize() {
		ClasspathSource commandant = ClasspathSource.of(CommandantMessages.class, configura.get());
		writeMissing(commandant, dataPath.resolve(LANGUAGES));
		semantica.replace(COMMANDANT, Layer.owned(COMMANDANT, commandant, Layer.DEFAULTS));

		add(CORE, IdenticaMessages.class, dataPath);
	}

	@Override
	public void shutdown() {
		semantica.close();
	}

	@Override
	public @NotNull Messenger<Actor, Component> messenger() {
		return messenger;
	}

	@Override
	public @NotNull Component reason(@Nullable Actor actor, @NotNull List<Message> messages) {
		Recipient recipient = actor != null ? messenger.recipient(actor) : CONNECTING;
		List<Component> lines = messages.stream()
				.map(message -> messenger.word(recipient, message))
				.toList();

		return Component.join(JoinConfiguration.newlines(), lines);
	}

	@Override
	public boolean has(@NotNull String key) {
		Catalog catalog = semantica.getCatalog();

		return catalog.getLocales().stream().anyMatch(locale -> catalog.entry(locale, key).isPresent());
	}

	@Override
	public @NotNull TextSource add(@NotNull String owner, @NotNull Class<?> anchor, @NotNull Path folder) {
		Path languages = folder.resolve(LANGUAGES);
		ClasspathSource defaults = ClasspathSource.of(anchor, configura.get());
		writeMissing(defaults, languages);
		semantica.replace(owner,
				Layer.owned(owner, defaults, Layer.DEFAULTS),
				Layer.owned(owner, FileSource.of(languages, configura.get()), Layer.OVERRIDES)
		);
		Path display = folder.resolve(DISPLAY);
		writeMissingDisplay(anchor, display);
		addDisplay(owner, display);

		return () -> {
			if (!displays.remove(owner, display)) return;

			semantica.remove(owner);
			messenger.displays().remove(owner);
		};
	}

	/**
	 * Reads the language and display files again.
	 *
	 * @param event the reload
	 */
	@IdenticEvent
	public void onReloaded(@NotNull IdenticaReloadedEvent event) {
		semantica.reload();
		displays.forEach(this::addDisplay);
	}

	// The settings change with a reload, so they are resolvers, which a text asks when it is sent.
	private void languages(LanguageOptions languages) {
		languages.fallback(Locale.ENGLISH)
				.clientLanguage(false)
				.resolver(recipient -> settings.get().getLanguage().isClientLanguage() ? recipient.clientLanguage() : Optional.empty())
				.resolver(recipient -> Optional.of(Locale.forLanguageTag(settings.get().getLanguage().getFallback())));
	}

	private void addDisplay(String owner, Path file) {
		displays.put(owner, file);
		try {
			messenger.displays().add(owner, file);
		} catch (DisplayFileException exception) {
			Logger.warn("The display file %s cannot be read, its texts are shown in the chat: %s", file, exception.getMessage());
		}
	}

	private static void writeMissingDisplay(Class<?> anchor, Path file) {
		if (Files.exists(file)) return;

		try (InputStream shipped = anchor.getResourceAsStream(DISPLAY)) {
			if (shipped == null) return;

			Files.createDirectories(file.getParent());
			Files.copy(shipped, file);
		} catch (IOException exception) {
			Logger.warn("The default display file cannot be written to %s: %s", file, exception.getMessage());
		}
	}

	private static void writeMissing(ClasspathSource defaults, Path languages) {
		try {
			defaults.writeMissing(languages);
		} catch (IOException exception) {
			Logger.warn("The default texts cannot be written to %s: %s", languages, exception.getMessage());
		}
	}
}
