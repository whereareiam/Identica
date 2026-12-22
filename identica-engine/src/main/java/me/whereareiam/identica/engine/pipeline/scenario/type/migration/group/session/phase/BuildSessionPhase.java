package me.whereareiam.identica.engine.pipeline.scenario.type.migration.group.session.phase;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.engine.pipeline.scenario.shared.group.session.phase.base.AbstractBuildSessionPhase;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.migration.MigrationContext;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.scenario.type.migration.SessionState;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Singleton
public class BuildSessionPhase extends AbstractBuildSessionPhase<MigrationContext, SessionState> {
	@Inject
	public BuildSessionPhase(ScenarioMessages scenarioMessages) {
		super(scenarioMessages);
	}

	@Override
	public @NotNull Class<SessionState> stateType() {
		return SessionState.class;
	}

	@Override
	protected @Nullable MigrationContext resolveContext(
			@NotNull SessionState state,
			@NotNull PipelineState pipelineState
	) {
		PipelineType pipelineType = pipelineState.getPipelineType();
		if (pipelineType == null)
			return null;
		return pipelineState.getScenario(pipelineType) instanceof MigrationContext migrationContext
				? migrationContext
				: null;
	}

	@Override
	protected void storeContext(@NotNull SessionState state, @NotNull MigrationContext context) {
		state.setContext(context);
	}

	@Override
	protected void storeSession(@NotNull SessionState state, @NotNull Session session) {
		state.setSession(session);
	}

	@Override
	protected @NotNull Message sessionBuildMissingMessage(@NotNull ScenarioMessages messages) {
		return messages.session().buildMissing(PipelineType.MIGRATION);
	}

}
