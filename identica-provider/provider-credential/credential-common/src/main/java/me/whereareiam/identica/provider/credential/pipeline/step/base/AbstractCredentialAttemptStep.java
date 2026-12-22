package me.whereareiam.identica.provider.credential.pipeline.step.base;

import com.google.inject.Provider;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.provider.credential.CredentialPrompts;
import me.whereareiam.identica.provider.credential.event.authentication.AuthenticationAttemptDecision;
import me.whereareiam.identica.provider.credential.event.authentication.AuthenticationAttemptFailedEvent;
import me.whereareiam.identica.provider.credential.event.authentication.AuthenticationAttemptSucceededEvent;
import me.whereareiam.identica.provider.credential.model.CredentialAccount;
import me.whereareiam.identica.provider.credential.model.authentication.AuthenticationAttemptContext;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public abstract class AbstractCredentialAttemptStep extends AbstractCredentialStatefulStep {
	private final EventManager eventManager;

	protected AbstractCredentialAttemptStep(
			@NotNull String name,
			@NotNull Provider<Engine> coreSettingsProvider,
			@NotNull EventManager eventManager
	) {
		super(name, coreSettingsProvider);
		this.eventManager = eventManager;
	}

	/**
	 * Records a wrong password: asks again, with a warning when few attempts are left, or refuses the player who has
	 * none left.
	 */
	protected final @NotNull StepResult rejectPassword(
			@NotNull CredentialAccount credential,
			@NotNull ScenarioContext context,
			@NotNull Message invalid
	) {
		AuthenticationAttemptFailedEvent event = new AuthenticationAttemptFailedEvent(attemptContext(credential, context), null);
		eventManager.call(event);
		AuthenticationAttemptDecision decision = event.getDecision() != null ? event.getDecision() : AuthenticationAttemptDecision.allow();

		if (decision.isDeny()) return StepResult.denied(texts(decision.getDenyMessage()));

		return StepResult.waiting(CredentialPrompts.PASSWORD, texts(invalid, decision.getWarningMessage()));
	}

	protected final void clearBruteForce(
			@NotNull CredentialAccount credential,
			@NotNull ScenarioContext context
	) {
		eventManager.call(new AuthenticationAttemptSucceededEvent(attemptContext(credential, context)));
	}

	private @NotNull AuthenticationAttemptContext attemptContext(
			@NotNull CredentialAccount credential,
			@NotNull ScenarioContext context
	) {
		return new AuthenticationAttemptContext(
				credential,
				context.getConnectionUniqueId(),
				context.getAccountUniqueId(),
				context.getUsername(),
				context.getIp()
		);
	}

	private static @NotNull Message[] texts(@Nullable Message... messages) {
		return Arrays.stream(messages).filter(Objects::nonNull).toArray(Message[]::new);
	}
}
