package me.whereareiam.identica.feature.restriction.join.pipeline.phase.base;

import me.whereareiam.identica.feature.restriction.RestrictionService;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionWording;
import me.whereareiam.identica.feature.restriction.join.config.JoinRestrictionSettings;
import me.whereareiam.identica.feature.restriction.join.config.defaults.JoinRestrictionSettingsDefaults;
import me.whereareiam.identica.feature.restriction.join.pipeline.scenario.type.authentication.group.identity.phase.EnforceAuthenticationJoinRestrictionPhase;
import me.whereareiam.identica.feature.restriction.join.pipeline.scenario.type.registration.group.identity.phase.EnforceRegistrationJoinRestrictionPhase;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.pipeline.state.scenario.shared.item.IdentityMetaItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class JoinRestrictionResumeBypassTest {
	@Test
	void defaultsEnforceRestrictionsAndEachScenarioOptsInSeparately() {
		JoinRestrictionSettings settings = new JoinRestrictionSettingsDefaults().supply(new JoinRestrictionSettings());
		RestrictionService restrictions = mock(RestrictionService.class);
		JoinRestrictionWording wording = mock(JoinRestrictionWording.class);
		AbstractEnforceJoinRestrictionPhase<?, ?> authentication = new EnforceAuthenticationJoinRestrictionPhase(
				restrictions, wording, () -> settings
		);
		AbstractEnforceJoinRestrictionPhase<?, ?> registration = new EnforceRegistrationJoinRestrictionPhase(
				restrictions, wording, () -> settings
		);
		PipelineState resumed = PipelineState.initial();
		resumed.put(IdentityMetaItem.KEY, new IdentityMetaItem(true));

		assertFalse(authentication.allowResumeBypass(settings, resumed));
		assertFalse(registration.allowResumeBypass(settings, resumed));
		settings.getResumeBypass().setAuthentication(true);
		assertTrue(authentication.allowResumeBypass(settings, resumed));
		assertFalse(registration.allowResumeBypass(settings, resumed));
		settings.getResumeBypass().setAuthentication(false);
		settings.getResumeBypass().setRegistration(true);
		assertFalse(authentication.allowResumeBypass(settings, resumed));
		assertTrue(registration.allowResumeBypass(settings, resumed));
		assertFalse(registration.allowResumeBypass(settings, PipelineState.initial()));
		resumed.put(IdentityMetaItem.KEY, new IdentityMetaItem(false));
		assertFalse(registration.allowResumeBypass(settings, resumed));
	}
}
