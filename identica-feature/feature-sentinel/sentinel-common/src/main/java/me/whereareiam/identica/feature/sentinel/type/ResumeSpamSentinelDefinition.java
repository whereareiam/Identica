package me.whereareiam.identica.feature.sentinel.type;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.sentinel.SentinelDefinition;
import me.whereareiam.identica.feature.sentinel.SentinelMessages;
import me.whereareiam.identica.feature.sentinel.model.SentinelContext;
import me.whereareiam.identica.feature.sentinel.model.SentinelPolicy;
import me.whereareiam.identica.feature.sentinel.model.config.SentinelSettings;
import me.whereareiam.identica.feature.sentinel.type.SentinelMode;
import me.whereareiam.identica.feature.sentinel.type.SentinelScope;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ResumeSpamSentinelDefinition implements SentinelDefinition {
	private static final SentinelScope[] SCOPES = new SentinelScope[]{
			SentinelScope.PROCESS,
			SentinelScope.RESUME,
			SentinelScope.ADVANCE
	};

	private final Provider<SentinelSettings> settingsProvider;
	private final SentinelMessages messages;

	@Override
	public String id() {
		return "resume-spam";
	}

	@Override
	public SentinelScope[] scopes() {
		return SCOPES;
	}

	@Override
	public SentinelMode modeFor(SentinelScope scope) {
		return SentinelMode.RECORD;
	}

	@Override
	public SentinelPolicy policy(SentinelContext ctx) {
		if (!settingsProvider.get().isEnabled()) return new SentinelPolicy();
		SentinelPolicy policy = settingsProvider.get().getSentinels().getResumeSpam();
		if (policy.getLockout() == null) {
			policy.setLockout(new SentinelPolicy.Lockout());
		}

		policy.getLockout().setMessageSupplier((ignored, remainingSeconds) -> messages.resumeSpam(Math.max(0L, remainingSeconds)));
		return policy;
	}
}
