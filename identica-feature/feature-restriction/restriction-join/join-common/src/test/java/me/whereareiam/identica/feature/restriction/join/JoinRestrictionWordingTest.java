package me.whereareiam.identica.feature.restriction.join;

import me.whereareiam.identica.feature.restriction.type.RestrictionSignal;
import me.whereareiam.identica.provider.ProviderOperations;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Join Restriction Wording")
class JoinRestrictionWordingTest {
	private final JoinRestrictionMessages messages = new GeneratedJoinRestrictionMessages();
	private final ProviderOperations providers = mock(ProviderOperations.class);
	private final JoinRestrictionWording wording = new JoinRestrictionWording(messages, providers);

	@DisplayName("Words a refusal with the provider's name and the signals it lets through")
	@Test
	void wordsARefusal() {
		when(providers.displayProviderName("premium")).thenReturn("Premium");
		Set<RestrictionSignal> allow = new LinkedHashSet<>(List.of(RestrictionSignal.of("linked"), RestrictionSignal.of("ip")));

		assertEquals(messages.denied("Premium", "premium", Value.text("linked, ip")), wording.denied("premium", allow));
	}

	@DisplayName("Words a refusal of everyone, by a provider without a name")
	@Test
	void wordsARefusalOfEveryone() {
		assertEquals(messages.denied("premium", "premium", Value.nested(messages.nobody())), wording.denied("premium", Set.of()));
	}
}
