package me.whereareiam.identica.provider.premium.completion;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.recognition.store.RecognizedConnectionStore;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.pipeline.completion.CompletionContext;
import me.whereareiam.identica.provider.premium.GeneratedPremiumMessages;
import me.whereareiam.identica.provider.premium.PremiumMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@DisplayName("Premium Completion Step")
class PremiumCompletionStepTest {
	private final PremiumMessages messages = new GeneratedPremiumMessages();
	private final TestIdentity player = new TestIdentity(UUID.randomUUID(), UUID.randomUUID(), "PlayerOne");

	@DisplayName("Uses the recognition completion message for recognized authentication")
	@Test
	void authenticationUsesRecognitionMessageWhenAuthenticationRecognized() {
		PremiumCompletionStep step = step(recognizedStore(true));

		step.execute(context(PipelineType.AUTHENTICATION));

		assertEquals(List.of(messages.completion().recognition().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Keeps the migration completion message even when recognition was applied")
	@Test
	void migrationIgnoresReusedSessionMessageWhenAuthenticationRecognized() {
		PremiumCompletionStep step = step(recognizedStore(true));

		step.execute(context(PipelineType.MIGRATION));

		assertEquals(List.of(messages.completion().migration().message()), player.getSent());
	}

	@DisplayName("Uses the registration completion message when one is configured")
	@Test
	void registrationUsesRegistrationMessageWhenConfigured() {
		PremiumCompletionStep step = step(recognizedStore(false));

		step.execute(context(PipelineType.REGISTRATION));

		assertEquals(List.of(messages.completion().registration().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Keeps the registration completion message even when recognition was applied")
	@Test
	void registrationIgnoresReusedSessionMessageWhenAuthenticationRecognized() {
		PremiumCompletionStep step = step(recognizedStore(true));

		step.execute(context(PipelineType.REGISTRATION));

		assertEquals(List.of(messages.completion().registration().message("PlayerOne")), player.getSent());
	}

	@DisplayName("Uses the authentication completion message while recognition is not installed")
	@Test
	void authenticationCompletesWithoutRecognitionBindings() {
		PremiumCompletionStep step = new PremiumCompletionStep(messages, features(false), Guice.createInjector());

		step.execute(context(PipelineType.AUTHENTICATION));

		assertEquals(List.of(messages.completion().authentication().message("PlayerOne")), player.getSent());
	}

	private static FeatureRegistry features(boolean installed) {
		FeatureRegistry features = mock(FeatureRegistry.class);
		when(features.isEnabled("premium", "recognition")).thenReturn(installed);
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
						.providerId("premium")
						.providerSubject("premium-subject")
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

	private PremiumCompletionStep step(RecognizedConnectionStore store) {
		return new PremiumCompletionStep(messages, features(true), injector(store));
	}
}
