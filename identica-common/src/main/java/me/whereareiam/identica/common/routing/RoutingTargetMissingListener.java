package me.whereareiam.identica.common.routing;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.routing.RoutingTargetMissingEvent;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.routing.RoutingIntent;
import me.whereareiam.identica.text.ConnectionMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.Nullable;

@Singleton
public class RoutingTargetMissingListener implements EventListener {
	private final ConnectionMessages messages;
	private final ScenarioMessages scenarioMessages;

	@Inject
	public RoutingTargetMissingListener(
			ConnectionMessages messages,
			ScenarioMessages scenarioMessages,
			EventManager eventManager
	) {
		this.messages = messages;
		this.scenarioMessages = scenarioMessages;
		eventManager.register(this);
	}

	@IdenticEvent
	public void onTargetMissing(RoutingTargetMissingEvent event) {
		RoutingIntent intent = event.getIntent();
		String server = intent.getEndpoint().getServer();
		if (server == null || server.isBlank()) return;

		String actor = event.getUsername() != null && !event.getUsername().isBlank()
				? event.getUsername()
				: event.getConnectionUniqueId().toString();
		Logger.warn("Routing target server %s not found for %s", server, actor);

		event.setDisconnect(true);
		if (event.getMessage() == null) event.setMessage(missingServer(intent.getPipelineType()));
	}

	private Message missingServer(@Nullable PipelineType scenario) {
		return scenario == null ? messages.missingServer() : scenarioMessages.missingServer(scenario);
	}
}
