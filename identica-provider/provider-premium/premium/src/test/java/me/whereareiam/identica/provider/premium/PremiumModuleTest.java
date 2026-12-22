package me.whereareiam.identica.provider.premium;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import com.google.inject.name.Names;
import com.google.inject.util.Modules;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.handshake.HandshakeStore;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.pipeline.completion.extension.CompletionExtensionRegistry;
import me.whereareiam.identica.pipeline.extension.PipelineExtensionRegistry;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.provider.ProviderAttemptStore;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.provider.premium.command.PremiumCommand;
import me.whereareiam.identica.provider.premium.completion.PremiumCompletionStep;
import me.whereareiam.identica.provider.premium.config.PremiumCommands;
import me.whereareiam.identica.provider.premium.config.provider.PremiumCommandsProvider;
import me.whereareiam.identica.provider.premium.config.provider.PremiumSettingsProvider;
import me.whereareiam.identica.provider.premium.profile.PremiumProfileStore;
import me.whereareiam.identica.provider.premium.resolver.PremiumProfileLookup;
import me.whereareiam.identica.provider.selection.ProviderSelector;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.provider.ProviderGuarantee;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Premium Module")
class PremiumModuleTest {
	@DisplayName("Declares that Premium owns usernames, and the features it takes part in")
	@Test
	void declaresOnlyAuthoritativeUsernameCapabilityAndOptionalFeatures() {
		PremiumProvider provider = new PremiumProvider();
		assertEquals(Set.of(ProviderGuarantee.OWNED_USERNAME), provider.guarantees());

		assertEquals(Set.of("verification", "recognition", "restriction", "restriction-join", "sentinel"), provider.supportedFeatures());
		assertTrue(provider.libraries().toLibraryRequests().isEmpty());
	}

	@DisplayName("Builds the provider without the features it can do without, described by its text")
	@Test
	void constructsProviderWiringWithFeaturesDisabled() {
		PremiumCommandsProvider commandsProvider = mock(PremiumCommandsProvider.class);
		when(commandsProvider.get()).thenReturn(new PremiumCommands());
		Injector injector = Guice.createInjector(Modules.override(new PremiumModule()).with(binder -> {
			binder.bind(FeatureRegistry.class).toInstance(mock(FeatureRegistry.class));
			binder.bind(VerificationService.class).toInstance(mock(VerificationService.class));
			binder.bind(VerificationMessages.class).to(GeneratedVerificationMessages.class);
			binder.bind(PremiumSettingsProvider.class).toInstance(mock(PremiumSettingsProvider.class));
			binder.bind(PremiumCommandsProvider.class).toInstance(commandsProvider);
			binder.bind(ProviderLinkPersistenceService.class).toInstance(mock(ProviderLinkPersistenceService.class));
			binder.bind(EventManager.class).toInstance(mock(EventManager.class));
			binder.bind(ConnectionCoordinator.class).toInstance(mock(ConnectionCoordinator.class));
			binder.bind(PipelineStateStore.class).toInstance(mock(PipelineStateStore.class));
			binder.bind(SessionService.class).toInstance(mock(SessionService.class));
			binder.bind(TextService.class).toInstance(mock(TextService.class));
			binder.bind(MigrationService.class).toInstance(mock(MigrationService.class));
			binder.bind(Engine.class).toInstance(new Engine());
			binder.bind(SessionMessages.class).to(GeneratedSessionMessages.class);
			binder.bind(AccountPersistenceService.class).toInstance(mock(AccountPersistenceService.class));
			binder.bind(ProviderManager.class).toInstance(mock(ProviderManager.class));
			binder.bind(ProviderAttemptStore.class).toInstance(mock(ProviderAttemptStore.class));
			binder.bind(ProviderSelector.class).toInstance(mock(ProviderSelector.class));
			binder.bind(HandshakeStore.class).toInstance(mock(HandshakeStore.class));
			binder.bind(PremiumProfileLookup.class).toInstance(mock(PremiumProfileLookup.class));
			binder.bind(PremiumProfileStore.class).toInstance(mock(PremiumProfileStore.class));
			binder.bind(CompletionExtensionRegistry.class).toInstance(mock(CompletionExtensionRegistry.class));
			binder.bind(PipelineExtensionRegistry.class).toInstance(mock(PipelineExtensionRegistry.class));
			binder.bind(CommandService.class).toInstance(mock(CommandService.class));
		}));

		Set<Object> commands = injector.getInstance(Key.get(new TypeLiteral<Set<Object>>() {}, Names.named("premiumCommandInstances")));
		assertTrue(commands.stream().anyMatch(PremiumCommand.class::isInstance));
		assertNotNull(injector.getInstance(PremiumCompletionStep.class));
		assertEquals(new GeneratedPremiumMessages().description(), injector.getInstance(PremiumProvider.class).description());
		assertTrue(injector.getAllBindings().keySet().stream()
				.map(key -> key.getTypeLiteral().getRawType())
				.filter(type -> type.getName().startsWith("me.whereareiam.identica.feature."))
				.allMatch(Set.of(FeatureRegistry.class, VerificationService.class, VerificationMessages.class, GeneratedVerificationMessages.class)::contains));
	}
}
