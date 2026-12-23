package me.whereareiam.identica.provider.credential.completion;

import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Singleton;
import me.whereareiam.identica.feature.FeatureRegistry;
import me.whereareiam.identica.feature.recognition.store.RecognizedConnectionStore;
import me.whereareiam.identica.model.pipeline.completion.CompletionContext;
import me.whereareiam.identica.pipeline.completion.step.AbstractMessageCompletionStep;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Singleton
public class CredentialCompletionStep extends AbstractMessageCompletionStep {
	private final CredentialMessages messages;
	private final FeatureRegistry features;
	private final Injector injector;

	@Inject
	public CredentialCompletionStep(CredentialMessages messages, FeatureRegistry features, Injector injector) {
		super("password-completion");
		this.messages = messages;
		this.features = features;
		this.injector = injector;
	}

	@Override
	protected @NotNull Message message(@NotNull CompletionContext context) {
		CredentialMessages.Completion completion = messages.completion();
		String player = context.getIdentity().getUsername();
		if (context.getPipelineType() == PipelineType.MIGRATION) return completion.migration().message();
		if (context.getPipelineType() == PipelineType.REGISTRATION) return completion.registration().message(player);
		if (isRecognized(context)) return completion.recognition().message(player);

		return completion.authentication().message(player);
	}

	private boolean isRecognized(@NotNull CompletionContext context) {
		if (!features.isEnabled("credential", "recognition")) return false;
		UUID connectionUniqueId = context.getIdentity().getConnectionUniqueId();
		return connectionUniqueId != null && injector.getInstance(RecognizedConnectionStore.class).isRecognized(connectionUniqueId);
	}
}
