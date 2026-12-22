package me.whereareiam.identica.common.config;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.common.registry.RegistryConfiguration;
import me.whereareiam.identica.common.registry.ReloadableRegistry;
import me.whereareiam.identica.config.ConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

@DisplayName("Default Config Catalog")
class DefaultConfigCatalogTest {
	@DisplayName("Lists the documents of the core and of a provider's child injector, and skips other components")
	@Test
	void listsDocumentsOfEveryInjector() {
		Injector core = Guice.createInjector(new RegistryConfiguration());
		ReloadableRegistry registry = core.getInstance(ReloadableRegistry.class);
		Injector provider = core.createChildInjector();
		CoreCommands coreCommands = new CoreCommands();
		Settings settings = new Settings();
		ProviderCommands providerCommands = new ProviderCommands();
		new Document<>("commands", coreCommands, registry);
		new Document<>("settings", settings, registry);
		new Document<>("provider-commands", providerCommands, provider.getInstance(ReloadableRegistry.class));
		registry.register(() -> {});

		DefaultConfigCatalog catalog = new DefaultConfigCatalog(registry);

		assertEquals(3, catalog.documents().size());
		// documents of one class have no load order among each other
		assertEquals(Set.of(coreCommands, providerCommands), Set.copyOf(catalog.documents(CommandsDocument.class)));
	}

	@DisplayName("A provider's documents leave the catalog when the provider is unloaded")
	@Test
	void unregisteredDocumentsLeave() {
		ReloadableRegistry registry = new ReloadableRegistry();
		Document<ProviderCommands> document = new Document<>("provider-commands", new ProviderCommands(), registry);

		registry.unregister(document);

		assertEquals(List.of(), List.copyOf(new DefaultConfigCatalog(registry).documents(CommandsDocument.class)));
	}

	private interface CommandsDocument {
	}

	private static final class CoreCommands implements CommandsDocument {
	}

	private static final class ProviderCommands implements CommandsDocument {
	}

	private static final class Settings {
	}

	private static final class Document<T> extends ConfigProvider<T> {
		private final @NotNull T value;

		@SuppressWarnings("unchecked")
		private Document(@NotNull String fileName, @NotNull T value, @NotNull Registry<Reloadable> registry) {
			super(Path.of("."), fileName, (Class<? extends T>) value.getClass(), registry);
			this.value = value;
		}

		@Override
		protected @NotNull T load() {
			return value;
		}

		@Override
		protected Configura configura() {
			return Config.configured();
		}
	}
}
