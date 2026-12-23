package me.whereareiam.identica.addon.social.verification.setup;

import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Turning confirmed logins on and off")
class ConfirmationSwitchTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final LinkEntity LINK = LinkEntity.builder().uniqueId(ACCOUNT).platform("discord").userId("1").userName("mossfern").build();

	private final AtomicLong now = new AtomicLong(1_000);
	private final ConfirmationState state = mock(ConfirmationState.class);
	private final VerificationService verification = mock(VerificationService.class);
	private final SessionService sessions = mock(SessionService.class);
	private final OnlinePlayers players = mock(OnlinePlayers.class);
	private final Platforms platforms = mock(Platforms.class);
	private final CommandButtons buttons = mock(CommandButtons.class);
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final Identity player = mock(Identity.class);
	private final ConfirmationSwitch confirmation = new ConfirmationSwitch(state, verification, sessions, players, platforms, messages, buttons,
			() -> Instant.ofEpochMilli(now.get()));

	@BeforeEach
	void loggedIn() {
		when(platforms.nameOf("discord")).thenReturn("Discord");
		when(player.getUniqueId()).thenReturn(UUID.randomUUID());
		when(players.loggedIn(ACCOUNT)).thenReturn(Optional.of(player));
		when(sessions.findByConnection(eq(ACCOUNT), any())).thenReturn(CompletableFuture.completedFuture(
				Optional.of(Session.builder().uniqueId(ACCOUNT).providerId("Credential").build())));
		when(verification.isMethodAvailable("Credential", "social")).thenReturn(true);
		when(verification.findEnrollments(ACCOUNT)).thenReturn(List.of());
		when(buttons.run(any(), any())).thenReturn(Value.text("button"));
		when(buttons.run(any(), any(), any())).thenReturn(Value.text("button"));
	}

	@DisplayName("Is asked for on the platform and finished in the game")
	@Test
	void takesBothSides() {
		when(state.isOn(ACCOUNT)).thenReturn(true);

		assertEquals("ASK_IN_GAME", request(false));
		verify(state, never()).turnOff(any());
		confirmation.turnOff(player, ACCOUNT);

		verify(state).turnOff(ACCOUNT);
	}

	@DisplayName("Is not turned off from the game alone, nor after a while")
	@Test
	void needsThePlatform() {
		when(state.isOn(ACCOUNT)).thenReturn(true);
		confirmation.turnOff(player, ACCOUNT);

		request(false);
		now.addAndGet(Duration.ofMinutes(5).toMillis());
		confirmation.turnOff(player, ACCOUNT);

		request(false);
		confirmation.cancel(player, ACCOUNT);
		confirmation.turnOff(player, ACCOUNT);

		verify(state, never()).turnOff(any());
	}

	@DisplayName("Is not turned off by a request to turn it on")
	@Test
	void keepsRequestsApart() {
		request(true);
		confirmation.turnOff(player, ACCOUNT);

		verify(state, never()).turnOff(any());
	}

	@DisplayName("Confirms logins once the recovery codes are kept, but only when the member asked for it")
	@Test
	void selectsTheMethod() {
		confirmation.enrolled(ACCOUNT);
		verify(verification, never()).selectMethod(any(), any(), any());

		assertEquals("ASK_IN_GAME", request(true));
		confirmation.enrolled(ACCOUNT);

		verify(verification).selectMethod(ACCOUNT, "Credential", "social");
	}

	@DisplayName("Says when it cannot ask")
	@Test
	void saysWhy() {
		assertEquals("OK", request(false));

		when(verification.isMethodAvailable("Credential", "social")).thenReturn(false);
		assertEquals("NOT_AVAILABLE", request(true));

		when(players.loggedIn(ACCOUNT)).thenReturn(Optional.empty());
		assertEquals("NOT_ONLINE", request(true));
	}

	private String request(boolean on) {
		return confirmation.request(LINK, BotMessage.builder().on(on).build()).build().getStatus();
	}
}
