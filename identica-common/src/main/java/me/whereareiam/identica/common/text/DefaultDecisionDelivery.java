package me.whereareiam.identica.common.text;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.DecisionDelivery;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.auth.ConnectionDecision;
import me.whereareiam.identica.prompt.PromptService;
import org.jetbrains.annotations.NotNull;

/**
 * Hands the texts of a decision to the player or to the disconnect screen.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class DefaultDecisionDelivery implements DecisionDelivery {
	private final PromptService prompts;

	@Override
	public void deliver(@NotNull Identity identity, @NotNull ConnectionDecision decision) {
		switch (decision.getStatus()) {
			case WAIT -> ask(identity, decision);
			case DENY, REQUIRE_RECONNECT -> identity.disconnect(decision.getMessages());
			case ALLOW, NO_PENDING -> {
			}
		}
	}

	private void ask(@NotNull Identity identity, @NotNull ConnectionDecision decision) {
		if (decision.getPrompt() != null) prompts.open(identity, decision.getPrompt(), decision.getMessages());
		else decision.getMessages().forEach(identity::send);
	}
}
