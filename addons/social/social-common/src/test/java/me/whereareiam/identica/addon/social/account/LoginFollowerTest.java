package me.whereareiam.identica.addon.social.account;

import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.verification.login.LoginQuestions;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationSwitch;
import me.whereareiam.identica.event.session.SessionOpenedEvent;
import me.whereareiam.identica.identity.address.AccountAddressService;
import me.whereareiam.identica.logging.LoggingHelper;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.type.identity.address.AddressFamiliarity;
import me.whereareiam.identica.type.pipeline.PipelineType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Messages about logins")
class LoginFollowerTest {
	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final UUID CONNECTION = UUID.randomUUID();
	private static final String ADDRESS = "203.0.113.7";

	private final LinkStore links = mock(LinkStore.class);
	private final LoginQuestions questions = mock(LoginQuestions.class);
	private final AccountAddressService addresses = mock(AccountAddressService.class);
	private final NetworkNews news = mock(NetworkNews.class);
	private final LoginFollower follower = new LoginFollower(links, questions, mock(ConfirmationSwitch.class), addresses, news,
			mock(AccountNames.class), mock(LoggingHelper.class));

	@BeforeEach
	void linked() {
		link(true);
		when(addresses.familiarity(ACCOUNT, ADDRESS)).thenReturn(AddressFamiliarity.NEW);
	}

	@DisplayName("Say who logged in, where from, and whether the address is new")
	@Test
	void tells() {
		login();

		ArgumentCaptor<NetworkMessage.NetworkMessageBuilder> notice = ArgumentCaptor.forClass(NetworkMessage.NetworkMessageBuilder.class);
		verify(news).loginNotice(eq(new Member("discord", "1")), notice.capture());
		NetworkMessage message = notice.getValue().build();
		assertEquals(ADDRESS, message.getAddress());
		assertEquals(true, message.getNewAddress());
	}

	@DisplayName("Are left out when the member just confirmed the login, or does not want them")
	@Test
	void staysSilent() {
		when(questions.takeConfirmed(CONNECTION)).thenReturn(true);
		login();

		when(questions.takeConfirmed(CONNECTION)).thenReturn(false);
		link(false);
		login();

		verify(news, never()).loginNotice(any(), any());
	}

	@DisplayName("Never get in the way of the login")
	@Test
	void letsTheLoginContinue() {
		when(links.find(ACCOUNT)).thenThrow(new IllegalStateException("The database is away"));

		assertDoesNotThrow(this::login);
	}

	private void link(boolean notices) {
		when(links.find(ACCOUNT)).thenReturn(Optional.of(
				LinkEntity.builder().uniqueId(ACCOUNT).platform("discord").userId("1").userName("mossfern").notices(notices).build()));
	}

	private void login() {
		follower.onSessionOpened(new SessionOpenedEvent(CONNECTION, PipelineType.AUTHENTICATION,
				Session.builder().uniqueId(ACCOUNT).ip(ADDRESS).build()));
	}
}
