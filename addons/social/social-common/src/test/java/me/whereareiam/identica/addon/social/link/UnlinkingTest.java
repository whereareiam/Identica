package me.whereareiam.identica.addon.social.link;

import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Unlinking an account")
class UnlinkingTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final LinkEntity LINK = LinkEntity.builder().uniqueId(ACCOUNT).platform("discord").userId("1").userName("mossfern").build();

	private final LinkStore links = mock(LinkStore.class);
	private final ConfirmationState confirmation = mock(ConfirmationState.class);
	private final NetworkNews news = mock(NetworkNews.class);
	private final Unlinking unlinking = new Unlinking(links, confirmation, news, mock(AccountNames.class));

	@DisplayName("Is refused while logins are confirmed, so a stolen account on the platform cannot switch that off")
	@Test
	void keepsConfirmedAccounts() {
		when(confirmation.isOn(ACCOUNT)).thenReturn(true);

		assertFalse(unlinking.remove(LINK));

		verify(links, never()).remove(any());
		verify(confirmation, never()).turnOff(any());
	}

	@DisplayName("Is told to the bot once")
	@Test
	void tellsTheBot() {
		when(links.remove(ACCOUNT)).thenReturn(true, false);

		assertTrue(unlinking.remove(LINK));
		assertTrue(unlinking.remove(LINK));

		verify(news).linkRemoved(eq(new Member("discord", "1")), any());
	}

	@DisplayName("Takes the confirmation along when staff does it")
	@Test
	void letsStaffUnlink() {
		when(confirmation.isOn(ACCOUNT)).thenReturn(true);
		when(links.remove(ACCOUNT)).thenReturn(true);

		unlinking.force(LINK);

		verify(confirmation).turnOff(ACCOUNT);
		verify(news).linkRemoved(eq(new Member("discord", "1")), any());
	}
}
