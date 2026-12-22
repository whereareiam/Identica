package me.whereareiam.identica.feature.restriction.join.command;

import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.feature.restriction.RestrictionService;
import me.whereareiam.identica.feature.restriction.join.GeneratedJoinRestrictionMessages;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionMessages;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionType;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionWording;
import me.whereareiam.identica.feature.restriction.model.RestrictionStatus;
import me.whereareiam.identica.feature.restriction.type.RestrictionSignal;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.provider.ProviderOperations;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Join Restriction Command")
class JoinRestrictionCommandTest {
	private static final Value LINKED = Value.text("linked");

	private final JoinRestrictionMessages messages = new GeneratedJoinRestrictionMessages();
	private final ProviderOperations providers = mock(ProviderOperations.class);
	private final RestrictionService restrictions = mock(RestrictionService.class);
	private final Actor admin = mock(Actor.class);
	private final JoinRestrictionCommand command = new JoinRestrictionCommand(
			messages,
			new JoinRestrictionWording(messages, providers),
			restrictions
	);

	@BeforeEach
	void loadPremium() {
		when(providers.displayProviderName("premium")).thenReturn("Premium");
		when(restrictions.status(JoinRestrictionType.TYPE, "premium")).thenReturn(Optional.of(status("premium", false, true)));
		when(restrictions.status(JoinRestrictionType.TYPE, "unknown")).thenReturn(Optional.empty());
	}

	@DisplayName("Tells what a provider still lets through once its restriction is on")
	@Test
	void enables() {
		when(restrictions.enable(JoinRestrictionType.TYPE, "premium")).thenReturn(status("premium", true, true));

		command.enable(admin, "premium");

		verify(admin).send(messages.enabled("Premium", "premium", LINKED));
	}

	@DisplayName("Tells when a restriction could not be turned on")
	@Test
	void failsToEnable() {
		when(restrictions.enable(JoinRestrictionType.TYPE, "premium")).thenReturn(status("premium", false, true));

		command.enable(admin, "premium");

		verify(admin).send(messages.enableFailed("premium"));
	}

	@DisplayName("Tells that a restriction was turned off")
	@Test
	void disables() {
		when(restrictions.disable(JoinRestrictionType.TYPE, "premium")).thenReturn(status("premium", false, true));

		command.disable(admin, "premium");

		verify(admin).send(messages.disabled("Premium", "premium"));
	}

	@DisplayName("Changes nothing for an unknown provider and names it")
	@Test
	void namesAnUnknownProvider() {
		command.enable(admin, "unknown");
		command.disable(admin, "unknown");
		command.status(admin, "unknown");

		verify(admin, times(3)).send(messages.providerNotFound("unknown"));
		verify(restrictions, never()).enable(any(), any());
		verify(restrictions, never()).disable(any(), any());
	}

	@DisplayName("Shows the restriction of one provider")
	@Test
	void showsOneProvider() {
		command.status(admin, "premium");

		verify(admin).send(messages.status("Premium", "premium", false, LINKED));
	}

	@DisplayName("Lists every provider, with what it lets through when it lets something through")
	@Test
	void listsEveryProvider() {
		when(restrictions.statuses(JoinRestrictionType.TYPE)).thenReturn(List.of(status("premium", true, true), status("credential", false, false)));

		command.status(admin, null);

		verify(admin).send(messages.statuses(CommandLinks.lines(List.of(
				Value.nested(messages.restricted("Premium", "premium", true, LINKED)),
				Value.nested(messages.open("credential", "credential", false))
		))));
	}

	@DisplayName("Tells when there is no provider to list")
	@Test
	void hasNoProviders() {
		when(restrictions.statuses(JoinRestrictionType.TYPE)).thenReturn(List.of());

		command.status(admin, " ");

		verify(admin).send(messages.noProviders());
	}

	private static RestrictionStatus status(String providerId, boolean active, boolean letsLinkedThrough) {
		Set<RestrictionSignal> allow = letsLinkedThrough ? Set.of(RestrictionSignal.of("linked")) : Set.of();

		return RestrictionStatus.of(JoinRestrictionType.TYPE, providerId, active, true, allow);
	}
}
