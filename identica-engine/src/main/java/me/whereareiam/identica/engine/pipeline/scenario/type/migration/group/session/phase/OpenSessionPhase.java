package me.whereareiam.identica.engine.pipeline.scenario.type.migration.group.session.phase;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.engine.pipeline.scenario.shared.group.session.phase.base.AbstractOpenSessionPhase;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.migration.MigrationContext;
import me.whereareiam.identica.pipeline.state.scenario.type.migration.SessionState;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

@Singleton
public class OpenSessionPhase extends AbstractOpenSessionPhase<MigrationContext, SessionState> {
	@Inject
	public OpenSessionPhase(
			SessionService sessionService,
			ScenarioMessages scenarioMessages,
			SessionMessages sessionMessages,
			EventManager eventManager
	) {
		super(sessionService, scenarioMessages, sessionMessages, eventManager);
	}

	@Override
	public @NotNull Class<SessionState> stateType() {
		return SessionState.class;
	}

	@Override
	protected @NotNull PipelineType pipelineType() {
		return PipelineType.MIGRATION;
	}

	@Override
	protected @NotNull Message failedMessage(@NotNull ScenarioMessages messages) {
		return messages.failed(PipelineType.MIGRATION);
	}

	@Override
	protected MigrationContext resolveContext(@NotNull SessionState state) {
		return state.getContext();
	}

	@Override
	protected Session resolveSession(@NotNull SessionState state) {
		return state.getSession();
	}

}
