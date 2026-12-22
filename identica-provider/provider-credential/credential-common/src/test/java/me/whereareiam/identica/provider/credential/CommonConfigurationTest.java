package me.whereareiam.identica.provider.credential;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import com.google.inject.name.Names;
import com.google.inject.util.Modules;
import me.whereareiam.identica.ConnectionCoordinator;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.persistence.AccountReservationPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderProfilePersistenceService;
import me.whereareiam.identica.pipeline.state.PipelineStateStore;
import me.whereareiam.identica.provider.credential.command.CredentialCommand;
import me.whereareiam.identica.provider.credential.completion.CredentialCompletionStep;
import me.whereareiam.identica.provider.credential.config.provider.CredentialCommandsProvider;
import me.whereareiam.identica.provider.credential.config.provider.CredentialSettingsProvider;
import me.whereareiam.identica.provider.credential.cryptography.CryptographyService;
import me.whereareiam.identica.provider.credential.database.CredentialAccountPersistenceService;
import me.whereareiam.identica.provider.credential.pipeline.CredentialPipelineExtension;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@DisplayName("Common Configuration")
class CommonConfigurationTest {
	@DisplayName("Builds the provider without the features it can do without")
	@Test
	void constructsProviderWiringWithFeaturesDisabled() {
		Injector injector = Guice.createInjector(Modules.override(new CommonConfiguration()).with(binder -> {
			binder.bind(FeatureRegistry.class).toInstance(mock(FeatureRegistry.class));
			binder.bind(VerificationService.class).toInstance(mock(VerificationService.class));
			binder.bind(VerificationMessages.class).to(GeneratedVerificationMessages.class);
			binder.bind(CredentialSettingsProvider.class).toInstance(mock(CredentialSettingsProvider.class));
			binder.bind(CredentialCommandsProvider.class).toInstance(mock(CredentialCommandsProvider.class));
			binder.bind(ProviderLinkPersistenceService.class).toInstance(mock(ProviderLinkPersistenceService.class));
			binder.bind(ProviderProfilePersistenceService.class).toInstance(mock(ProviderProfilePersistenceService.class));
			binder.bind(AccountReservationPersistenceService.class).toInstance(mock(AccountReservationPersistenceService.class));
			binder.bind(AccountService.class).toInstance(mock(AccountService.class));
			binder.bind(EventManager.class).toInstance(mock(EventManager.class));
			binder.bind(ConnectionCoordinator.class).toInstance(mock(ConnectionCoordinator.class));
			binder.bind(PipelineStateStore.class).toInstance(mock(PipelineStateStore.class));
			binder.bind(SessionService.class).toInstance(mock(SessionService.class));
			binder.bind(DecisionDelivery.class).toInstance(mock(DecisionDelivery.class));
			binder.bind(MigrationService.class).toInstance(mock(MigrationService.class));
			binder.bind(Engine.class).toInstance(new Engine());
			binder.bind(SessionMessages.class).to(GeneratedSessionMessages.class);
			binder.bind(CryptographyService.class).toInstance(mock(CryptographyService.class));
			binder.bind(CredentialAccountPersistenceService.class).toInstance(mock(CredentialAccountPersistenceService.class));
		}));

		Set<Object> commands = injector.getInstance(Key.get(new TypeLiteral<Set<Object>>() {}, Names.named("credentialCommandInstances")));
		assertTrue(commands.stream().anyMatch(CredentialCommand.class::isInstance));
		assertNotNull(injector.getInstance(CredentialCompletionStep.class));
		assertNotNull(injector.getInstance(CredentialPipelineExtension.class));
		assertTrue(injector.getAllBindings().keySet().stream()
				.map(key -> key.getTypeLiteral().getRawType())
				.filter(type -> type.getName().startsWith("me.whereareiam.identica.feature."))
				.allMatch(Set.of(FeatureRegistry.class, VerificationService.class, VerificationMessages.class, GeneratedVerificationMessages.class)::contains));
	}
}
