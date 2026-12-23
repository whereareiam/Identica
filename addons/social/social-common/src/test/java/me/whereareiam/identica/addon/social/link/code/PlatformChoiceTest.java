package me.whereareiam.identica.addon.social.link.code;

import me.whereareiam.identica.addon.social.connection.platform.Platform;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Choosing where to link an account")
class PlatformChoiceTest {
	private static final UUID ACCOUNT = UUID.randomUUID();

	private final Platforms platforms = mock(Platforms.class);
	private final CodeIssue codes = mock(CodeIssue.class);
	private final CommandButtons buttons = mock(CommandButtons.class);
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final Identity player = mock(Identity.class);
	private final Platform discord = platform("discord", "Discord");
	private final Platform telegram = platform("telegram", "Telegram");
	private final PlatformChoice choice = new PlatformChoice(platforms, codes, messages, buttons);

	@BeforeEach
	void buttons() {
		when(buttons.run(messages.link().platform().option("Discord"), "social-link", "discord")).thenReturn(Value.text("click Discord"));
		when(buttons.run(messages.link().platform().option("Telegram"), "social-link", "telegram")).thenReturn(Value.text("click Telegram"));
	}

	@DisplayName("Is left out with one platform")
	@Test
	void skipsTheQuestion() {
		when(platforms.enabled()).thenReturn(List.of(discord));

		choice.start(player, ACCOUNT, null);

		verify(codes).start(player, ACCOUNT, discord);
		verify(player, never()).send(any(Message.class));
	}

	@DisplayName("Lists the platforms that can be reached")
	@Test
	void lists() {
		Platform pigeon = platform("pigeon", "Pigeon");
		when(pigeon.isReachable()).thenReturn(false);
		when(platforms.enabled()).thenReturn(List.of(discord, pigeon, telegram));

		choice.start(player, ACCOUNT, null);

		verify(player).send(messages.link().platform().choose(Value.joined(List.of(
				Value.text("click Discord"),
				Value.text("\n"),
				Value.text("click Telegram")
		))));
		verify(codes, never()).start(any(), any(), any());
	}

	@DisplayName("Goes on to the code of the chosen platform, and asks again for one that is not there")
	@Test
	void takesTheChoice() {
		when(platforms.enabled()).thenReturn(List.of(discord, telegram));

		choice.start(player, ACCOUNT, "Telegram");
		verify(codes).start(player, ACCOUNT, telegram);

		choice.start(player, ACCOUNT, "pigeon");
		verify(player).send(any(Message.class));
	}

	@DisplayName("Says when there is nowhere to link to")
	@Test
	void hasNothingToOffer() {
		when(platforms.enabled()).thenReturn(List.of());

		choice.start(player, ACCOUNT, null);

		when(discord.isReachable()).thenReturn(false);
		when(telegram.isReachable()).thenReturn(false);
		when(platforms.enabled()).thenReturn(List.of(discord, telegram));
		choice.start(player, ACCOUNT, null);

		verify(player, times(2)).send(messages.link().platform().nowhere());
	}

	private static Platform platform(String id, String name) {
		Platform platform = mock(Platform.class);
		when(platform.getId()).thenReturn(id);
		when(platform.getName()).thenReturn(name);
		when(platform.isReachable()).thenReturn(true);

		return platform;
	}
}
