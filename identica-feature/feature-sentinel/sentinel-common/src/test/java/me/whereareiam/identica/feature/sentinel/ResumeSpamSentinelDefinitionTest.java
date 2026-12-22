package me.whereareiam.identica.feature.sentinel;

import me.whereareiam.identica.feature.sentinel.model.SentinelContext;
import me.whereareiam.identica.feature.sentinel.model.SentinelPolicy;
import me.whereareiam.identica.feature.sentinel.model.config.SentinelSettings;
import me.whereareiam.identica.feature.sentinel.type.ResumeSpamSentinelDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Resume Spam Sentinel Definition")
class ResumeSpamSentinelDefinitionTest {
	@DisplayName("Tells the seconds left of the lockout, and never fewer than none")
	@Test
	void tellsTheSecondsLeft() {
		SentinelSettings settings = new SentinelSettings();
		SentinelSettings.Sentinels sentinels = new SentinelSettings.Sentinels();
		SentinelPolicy resumeSpam = new SentinelPolicy();
		resumeSpam.setEnabled(true);
		resumeSpam.setMaxAttempts(5);
		SentinelPolicy.Lockout lockout = new SentinelPolicy.Lockout();
		lockout.setEnabled(true);
		lockout.setDuration(Duration.ofSeconds(30));
		resumeSpam.setLockout(lockout);
		sentinels.setResumeSpam(resumeSpam);
		settings.setSentinels(sentinels);

		SentinelMessages messages = new GeneratedSentinelMessages();
		ResumeSpamSentinelDefinition definition = new ResumeSpamSentinelDefinition(() -> settings, messages);
		SentinelPolicy policy = definition.policy(SentinelContext.builder().username("player").ip("127.0.0.1").build());

		assertNotNull(policy.getLockout());
		assertNotNull(policy.getLockout().getMessageSupplier());
		assertEquals("resume-spam", definition.id());
		assertEquals(messages.resumeSpam(12L), policy.getLockout().getMessageSupplier().apply(null, 12L));
		assertEquals(messages.resumeSpam(0L), policy.getLockout().getMessageSupplier().apply(null, -1L));
	}
}
