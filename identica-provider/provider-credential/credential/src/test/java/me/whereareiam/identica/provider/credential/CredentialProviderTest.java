package me.whereareiam.identica.provider.credential;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.Module;
import com.google.inject.TypeLiteral;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.sentinel.SentinelDefinition;
import me.whereareiam.identica.feature.sentinel.SentinelService;
import me.whereareiam.identica.model.provider.dependency.ProviderLibrary;
import me.whereareiam.identica.pipeline.completion.extension.CompletionExtensionRegistry;
import me.whereareiam.identica.pipeline.extension.PipelineExtensionRegistry;
import me.whereareiam.identica.provider.credential.command.CommandRegistrar;
import me.whereareiam.identica.provider.credential.completion.CredentialCompletionExtension;
import me.whereareiam.identica.provider.credential.config.CredentialSettings;
import me.whereareiam.identica.provider.credential.pipeline.CredentialPipelineExtension;
import me.whereareiam.identica.provider.credential.sentinel.BruteForceSentinelDefinition;
import me.whereareiam.identica.text.TextService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Credential Provider")
class CredentialProviderTest {
	private final CredentialMessages messages = new GeneratedCredentialMessages();
	private final TextService textService = mock(TextService.class);
	private final TextService.TextSource texts = mock(TextService.TextSource.class);

	@BeforeEach
	void addsTexts() {
		when(textService.add(any(), any(), any())).thenReturn(texts);
	}

	@DisplayName("Declares no guarantee, the features it takes part in and the libraries of its cryptography")
	@Test
	void declaresOptionalParticipationAndOnlyCryptographyLibraries() {
		CredentialProvider provider = new CredentialProvider();
		assertTrue(provider.guarantees().isEmpty());

		assertEquals(Set.of("verification", "recognition", "restriction", "restriction-join", "sentinel"), provider.supportedFeatures());
		assertEquals(List.of("bcrypt", "argon2-jvm"), provider.libraries().getLibraries().stream().map(ProviderLibrary::getArtifactId).toList());
	}

	@DisplayName("Describes itself by its text")
	@Test
	void describesItselfByItsText() {
		assertEquals(messages.description(), provider(mock(FeatureRegistry.class), Guice.createInjector()).description());
	}

	@DisplayName("Adds its texts while it is enabled")
	@Test
	void addsItsTextsWhileEnabled() {
		CredentialProvider provider = provider(mock(FeatureRegistry.class), Guice.createInjector());

		provider.onEnable();
		verify(textService).add(eq("credential"), eq(CredentialMessages.class), any());
		verify(texts, never()).close();

		provider.onDisable();
		verify(texts).close();
	}

	@DisplayName("Starts and stops without the sentinel installed")
	@Test
	void enablesAndDisablesWithoutSentinelBindings() {
		FeatureRegistry features = mock(FeatureRegistry.class);
		Injector injector = Guice.createInjector();
		CredentialProvider provider = provider(features, injector);

		assertTrue(provider.featureModules(features).isEmpty());
		assertDoesNotThrow(provider::onEnable);
		assertDoesNotThrow(provider::onDisable);
	}

	@DisplayName("Registers its brute-force protection only when the sentinel is installed")
	@Test
	@SuppressWarnings("unchecked")
	void installsAndRegistersBruteForceOnlyWhenSentinelIsInstalled() {
		FeatureRegistry features = mock(FeatureRegistry.class);
		when(features.isAvailable("sentinel")).thenReturn(true);
		Registry<SentinelDefinition> registry = mock(Registry.class);
		List<Module> modules = new ArrayList<>(new CredentialProvider().featureModules(features));
		modules.add(binder -> {
			binder.bind(FeatureRegistry.class).toInstance(features);
			binder.bind(EventManager.class).toInstance(mock(EventManager.class));
			binder.bind(SentinelService.class).toInstance(mock(SentinelService.class));
			binder.bind(Key.get(new TypeLiteral<Registry<SentinelDefinition>>() {})).toInstance(registry);
			binder.bind(CredentialSettings.class).toInstance(new CredentialSettings());
			binder.bind(CredentialMessages.class).toInstance(messages);
		});
		Injector injector = Guice.createInjector(modules);
		CredentialProvider provider = provider(features, injector);

		provider.onEnable();
		provider.onDisable();

		SentinelDefinition definition = injector.getInstance(BruteForceSentinelDefinition.class);
		verify(registry).register(definition);
		verify(registry).unregister(definition);
	}

	private CredentialProvider provider(FeatureRegistry features, Injector injector) {
		return new CredentialProvider(
				mock(CommandRegistrar.class),
				mock(PipelineExtensionRegistry.class),
				mock(CompletionExtensionRegistry.class),
				mock(CredentialPipelineExtension.class),
				mock(CredentialCompletionExtension.class),
				textService,
				messages,
				features,
				injector
		);
	}
}
