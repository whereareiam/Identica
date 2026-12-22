package me.whereareiam.identica.engine.pipeline.scenario.shared.group.journey.phase;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.model.pipeline.PipelineResult;
import me.whereareiam.identica.model.pipeline.journey.JourneyStateItem;
import me.whereareiam.identica.model.pipeline.phase.PhaseResult;
import me.whereareiam.identica.pipeline.PipelinePhase;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.scenario.shared.JourneyState;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class LoadContextPhase implements PipelinePhase<JourneyState> {
	private final ScenarioMessages messages;

	@Override
	public @NotNull String id() {
		return "load-context";
	}

	@Override
	public int order() {
		return 100;
	}

	@Override
	public @NotNull Class<JourneyState> stateType() {
		return JourneyState.class;
	}

	@Override
	public @NotNull CompletionStage<PhaseResult<JourneyState>> execute(
			@NotNull PipelineState pipelineState,
			@NotNull JourneyState state
	) {
		if (state.getResult() != null)
			return CompletableFuture.completedFuture(PhaseResult.pass(state));

		PipelineType pipelineType = pipelineState.getPipelineType();
		ScenarioContext context = pipelineType != null ? pipelineState.getScenario(pipelineType) : null;
		if (pipelineType == null || context == null) {
			state.setResult(PipelineResult.failed(failureMessage(pipelineType)));
			return CompletableFuture.completedFuture(PhaseResult.pass(state));
		}

		state.setContext(context);
		state.setPending(pipelineState.get(JourneyStateItem.KEY).orElse(null));
		return CompletableFuture.completedFuture(PhaseResult.pass(state));
	}

	private @NotNull Message failureMessage(@Nullable PipelineType pipelineType) {
		return messages.failed(pipelineType != null ? pipelineType : PipelineType.AUTHENTICATION);
	}
}
