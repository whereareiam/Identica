package me.whereareiam.identica.provider.credential.completion;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.recognition.store.RecognizedConnectionStore;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.pipeline.completion.CompletionContext;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@DisplayName("Credential Completion Step")
class CredentialCompletionStepTest {
	private final CredentialMessages messages = new GeneratedCredentialMessages();
	private final TestIdentity player = new TestIdentity(UUID.randomUUID(), UUID.randomUUID(), "PlayerOne");

	@DisplayName("Uses the recognition completion message for recognized authentication")
	@Test
	void authenticationUsesRecognitionMessageWhenAuthenticationRecognized() {
		CredentialCompletionStep step = step(recognizedStore(true));

		step.execute(context(PipelineType.AUTHENTICATION));

		assertEquals(List.of(messages.completion().recognition().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Uses the authentication completion message for authentication pipelines")
	@Test
	void authenticationUsesAuthenticationCompletionMessage() {
		CredentialCompletionStep step = step(recognizedStore(false));

		step.execute(context(PipelineType.AUTHENTICATION));

		assertEquals(List.of(messages.completion().authentication().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Uses the registration completion message for registration pipelines")
	@Test
	void registrationUsesRegistrationCompletionMessage() {
		CredentialCompletionStep step = step(recognizedStore(false));

		step.execute(context(PipelineType.REGISTRATION));

		assertEquals(List.of(messages.completion().registration().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Uses the migration completion message for migration pipelines")
	@Test
	void migrationUsesMigrationCompletionMessage() {
		CredentialCompletionStep step = step(recognizedStore(true));

		step.execute(context(PipelineType.MIGRATION));

		assertEquals(List.of(messages.completion().migration().message()), player.getSent());
	}

	@DisplayName("Uses the authentication completion message while recognition is not installed")
	@Test
	void authenticationCompletesWithoutRecognitionBindings() {
		CredentialCompletionStep step = new CredentialCompletionStep(messages, features(false), Guice.createInjector());

		step.execute(context(PipelineType.AUTHENTICATION));

		assertEquals(List.of(messages.completion().authentication().message("PlayerOne")), player.getSent());
	}

	private static FeatureRegistry features(boolean installed) {
		FeatureRegistry features = mock(FeatureRegistry.class);
		when(features.isEnabled("credential", "recognition")).thenReturn(installed);
		return features;
	}

	private static Injector injector(RecognizedConnectionStore store) {
		return Guice.createInjector(binder -> binder.bind(RecognizedConnectionStore.class).toInstance(store));
	}

	private CompletionContext context(PipelineType pipelineType) {
		return CompletionContext.builder()
				.identity(player)
				.pipelineType(pipelineType)
				.session(Session.builder()
						.uniqueId(UUID.randomUUID())
						.providerId("credential")
						.providerSubject("player-one")
						.originalUsername("PlayerOne")
						.effectiveUsername("PlayerOne")
						.build())
				.build();
	}

	private RecognizedConnectionStore recognizedStore(boolean recognized) {
		RecognizedConnectionStore store = mock(RecognizedConnectionStore.class);
		when(store.isRecognized(any())).thenReturn(recognized);
		return store;
	}

	private CredentialCompletionStep step(RecognizedConnectionStore store) {
		return new CredentialCompletionStep(messages, features(true), injector(store));
	}
}
