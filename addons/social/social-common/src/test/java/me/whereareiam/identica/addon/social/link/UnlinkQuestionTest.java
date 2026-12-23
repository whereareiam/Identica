package me.whereareiam.identica.addon.social.link;

import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Asking whether to remove a link")
class UnlinkQuestionTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final LinkEntity LINK = link("1");
	private static final Value CONFIRM = Value.text("confirm");
	private static final Value CANCEL = Value.text("cancel");

	private final AtomicLong now = new AtomicLong(1_000);
	private final LinkStore links = mock(LinkStore.class);
	private final Unlinking unlinking = mock(Unlinking.class);
	private final Platforms platforms = mock(Platforms.class);
	private final CommandButtons buttons = mock(CommandButtons.class);
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final UnlinkQuestion question = new UnlinkQuestion(links, unlinking, platforms, messages, buttons, () -> Instant.ofEpochMilli(now.get()));

	@BeforeEach
	void linked() {
		when(links.find(ACCOUNT)).thenReturn(Optional.of(LINK));
		when(unlinking.remove(any())).thenReturn(true);
		when(platforms.nameOf("discord")).thenReturn("Discord");
		when(buttons.run(messages.button().confirm(), "social-link-remove-confirm")).thenReturn(CONFIRM);
		when(buttons.run(messages.button().cancel(), "social-link-remove-cancel")).thenReturn(CANCEL);
		when(buttons.line("social-link-remove")).thenReturn("/link remove");
	}

	@DisplayName("Removes the link once the player agrees, and only once")
	@Test
	void removesOnceConfirmed() {
		assertEquals(messages.link().removal().question("mossfern", "Discord", CONFIRM, CANCEL), question.ask(ACCOUNT));
		assertTrue(question.isOpen(ACCOUNT));
		verify(unlinking, never()).remove(any());

		assertEquals(messages.link().removal().removed(), question.confirm(ACCOUNT));
		verify(unlinking).remove(LINK);
		assertEquals(messages.link().removal().nothing("/link remove"), question.confirm(ACCOUNT));
	}

	@DisplayName("Keeps the link when the player says no")
	@Test
	void keepsOnceCancelled() {
		question.ask(ACCOUNT);

		assertEquals(messages.link().removal().kept(), question.cancel(ACCOUNT));
		assertEquals(messages.link().removal().nothing("/link remove"), question.cancel(ACCOUNT));
		assertEquals(messages.link().removal().nothing("/link remove"), question.confirm(ACCOUNT));
		verify(unlinking, never()).remove(any());
	}

	@DisplayName("Takes no answer after a while")
	@Test
	void expires() {
		question.ask(ACCOUNT);
		now.addAndGet(Duration.ofMinutes(5).toMillis());

		assertFalse(question.isOpen(ACCOUNT));
		assertEquals(messages.link().removal().nothing("/link remove"), question.confirm(ACCOUNT));
		verify(unlinking, never()).remove(any());
	}

	@DisplayName("Does not remove a link that took the place of the one asked about")
	@Test
	void belongsToTheLink() {
		question.ask(ACCOUNT);
		when(links.find(ACCOUNT)).thenReturn(Optional.of(link("2")));

		assertFalse(question.isOpen(ACCOUNT));
		assertEquals(messages.link().removal().nothing("/link remove"), question.confirm(ACCOUNT));
		verify(unlinking, never()).remove(any());
	}

	@DisplayName("Is refused without a link and while logins are confirmed over it")
	@Test
	void saysWhyNot() {
		assertNull(question.refusal(ACCOUNT));

		when(unlinking.isHeld(LINK)).thenReturn(true);
		assertEquals(messages.link().removal().confirmationOn("Discord"), question.refusal(ACCOUNT));

		when(links.find(ACCOUNT)).thenReturn(Optional.empty());
		assertEquals(messages.link().refusal().missing(), question.refusal(ACCOUNT));
	}

	@DisplayName("Keeps the link when confirming logins was turned on in the meantime")
	@Test
	void staysHeld() {
		question.ask(ACCOUNT);
		when(unlinking.remove(LINK)).thenReturn(false);

		assertEquals(messages.link().removal().confirmationOn("Discord"), question.confirm(ACCOUNT));
	}

	private static LinkEntity link(String user) {
		return LinkEntity.builder().uniqueId(ACCOUNT).platform("discord").userId(user).userName("mossfern").build();
	}
}
