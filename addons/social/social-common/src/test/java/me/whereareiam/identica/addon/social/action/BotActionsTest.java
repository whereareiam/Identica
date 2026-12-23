package me.whereareiam.identica.addon.social.action;

import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.LinkedAction;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.logging.LoggingHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("What a bot asks for")
class BotActionsTest {
	private static final UUID ACCOUNT = UUID.randomUUID();

	private final LinkStore links = mock(LinkStore.class);
	private final List<NetworkMessage> results = new ArrayList<>();
	private final BotActions actions = new BotActions(Map.of(
			ActionType.KICK, new LinkedAction(links, (link, message) -> ActionStatus.OK.result()),
			ActionType.BLOCK, (platform, message) -> {
				throw new IllegalStateException("The database is away");
			},
			ActionType.LOGIN_UNDELIVERED, (platform, message) -> ActionStatus.OK.result()
	), (platform, result) -> results.add(result), mock(LoggingHelper.class));

	@DisplayName("Is only done to accounts linked to the member it names")
	@Test
	void staysWithTheMember() {
		when(links.find(ACCOUNT, new Member("discord", "1"))).thenReturn(Optional.of(new LinkEntity()));

		assertEquals("OK", ask("account.kick", "1", ACCOUNT.toString()));
		assertEquals("NOT_LINKED", ask("account.kick", "2", ACCOUNT.toString()));
		assertEquals("NOT_LINKED", ask("telegram", "account.kick", "1", ACCOUNT.toString()), "the same id on another platform");
		assertEquals("NOT_LINKED", ask("account.kick", null, ACCOUNT.toString()));
		assertEquals("NOT_LINKED", ask("account.kick", "1", "not an id"));
		assertEquals("NOT_LINKED", ask("account.kick", "1", null));
	}

	@DisplayName("Always gets a result, also when it fails or is not known")
	@Test
	void answers() {
		assertEquals("FAILED", ask("account.block", "1", ACCOUNT.toString()));
		assertEquals("UNKNOWN_ACTION", ask("account.delete", "1", ACCOUNT.toString()));
		assertEquals("UNKNOWN_ACTION", ask("password.reset", "1", ACCOUNT.toString()));
		assertEquals("UNKNOWN_ACTION", ask(null, "1", ACCOUNT.toString()));
	}

	@DisplayName("Gets no result for a question that was not delivered")
	@Test
	void staysSilent() {
		actions.accept("discord", BotMessage.builder().id("b-1").type("login.undelivered").build());

		assertTrue(results.isEmpty());
	}

	private String ask(String type, String user, String account) {
		return ask("discord", type, user, account);
	}

	private String ask(String platform, String type, String user, String account) {
		results.clear();
		actions.accept(platform, BotMessage.builder().id("b-1").type(type).user(user).account(account).build());
		assertEquals("b-1", results.getFirst().getRequest());

		return results.getFirst().getStatus();
	}
}
