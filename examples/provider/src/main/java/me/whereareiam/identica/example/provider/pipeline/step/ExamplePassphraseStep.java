package me.whereareiam.identica.example.provider.pipeline.step;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.example.provider.ExampleMessages;
import me.whereareiam.identica.example.provider.ExampleProvider;
import me.whereareiam.identica.example.provider.config.ExampleSettings;
import me.whereareiam.identica.example.provider.pipeline.ExamplePassphraseAttempt;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.journey.step.AbstractStep;
import me.whereareiam.identica.pipeline.journey.step.StatefulStep;
import me.whereareiam.identica.pipeline.state.PipelineState;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * Waits until the player has typed the passphrase. Identica runs the step when the player joins, and again each
 * time {@code /passphrase} hands it an attempt; completing it completes this provider's part of the journey.
 */
@Singleton
public class ExamplePassphraseStep extends AbstractStep implements StatefulStep {
	/**
	 * What the step asks for: the passphrase, answered with {@code /passphrase <passphrase>}. An addon that shows
	 * prompts its own way, such as in a dialog, recognises it by its ID.
	 */
	public static final Prompt PASSPHRASE = Prompt.builder()
			.id("example:passphrase")
			.field(Prompt.Field.of("passphrase", Prompt.FieldType.SECRET))
			.command(ExampleProvider.PASSPHRASE_COMMAND)
			.build();

	private final Provider<ExampleSettings> settings;
	private final ExampleMessages messages;

	@Inject
	public ExamplePassphraseStep(Provider<ExampleSettings> settings, ExampleMessages messages) {
		super("example-passphrase");
		this.settings = settings;
		this.messages = messages;
	}

	@Override
	public @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		ExamplePassphraseAttempt attempt = state.get(ExamplePassphraseAttempt.KEY).orElse(null);
		if (attempt == null)
			return CompletableFuture.completedFuture(StepResult.waiting(PASSPHRASE, messages.prompt()));

		state.remove(ExamplePassphraseAttempt.KEY);
		if (!settings.get().getPassphrase().equals(attempt.getPassphrase()))
			return CompletableFuture.completedFuture(StepResult.waiting(PASSPHRASE, messages.invalid()));

		return CompletableFuture.completedFuture(StepResult.complete(context));
	}
}
