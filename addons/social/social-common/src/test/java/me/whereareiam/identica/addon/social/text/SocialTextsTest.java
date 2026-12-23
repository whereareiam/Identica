package me.whereareiam.identica.addon.social.text;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.configura.Config;
import me.whereareiam.identica.addon.social.account.AccountControl;
import me.whereareiam.identica.addon.social.account.BlockStep;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.io.InputStream;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("The addon's texts in the game")
class SocialTextsTest {
	/** Texts that are only shown within another one. Titles are told by their name. */
	private static final Set<String> PARTS = Set.of("social.link.code.copy", "social.link.platform.option", "social.button.confirm", "social.button.cancel");

	private final SocialMessages messages = new GeneratedSocialMessages();
	private final JsonNode shipped = shipped();

	@DisplayName("Each is a line with the prefix, a block in the chat or a screen with header and footer")
	@Test
	void haveOneOfTheFormats() {
		List<String> bare = new ArrayList<>();
		collectBare("social", shipped, bare);

		assertEquals(List.of(), bare);
	}

	@DisplayName("Those that disconnect a player are screens with header and footer")
	@Test
	void disconnectWithScreens() {
		UUID account = UUID.randomUUID();
		LinkEntity link = LinkEntity.builder().uniqueId(account).platform("discord").userId("1").userName("mossfern").blockedAt(1L).build();
		LinkStore links = mock(LinkStore.class);
		OnlinePlayers players = mock(OnlinePlayers.class);
		Platforms platforms = mock(Platforms.class);
		Identity player = mock(Identity.class);
		ScenarioContext login = mock(ScenarioContext.class);
		when(links.find(account)).thenReturn(Optional.of(link));
		when(players.connected(account)).thenReturn(Optional.of(player));
		when(platforms.nameOf("discord")).thenReturn("Discord");
		when(login.getAccountUniqueId()).thenReturn(account);

		AccountControl control = new AccountControl(links, players, platforms, messages, InstantSource.system());
		control.kick(link);
		control.block(link);
		ArgumentCaptor<Message> shown = ArgumentCaptor.forClass(Message.class);
		verify(player, times(2)).disconnect(shown.capture());

		List<Message> screens = new ArrayList<>(shown.getAllValues());
		screens.addAll(new BlockStep(links, platforms, messages).execute(login).join().getMessages());
		screens.add(messages.confirmation().login().refused("Discord"));

		assertEquals(4, screens.size());
		screens.forEach(screen -> assertTrue(isScreen(text(screen)), screen.getKey()));
	}

	private void collectBare(String key, JsonNode text, List<String> bare) {
		if (text.isObject()) {
			text.properties().forEach(entry -> collectBare(key + "." + entry.getKey(), entry.getValue(), bare));
			return;
		}

		boolean title = key.endsWith(".title") || key.endsWith(".subtitle");
		if (!title && !PARTS.contains(key) && !isLine(text) && !isBlock(text) && !isScreen(text)) bare.add(key);
	}

	private JsonNode text(Message message) {
		return shipped.at("/" + message.getKey().substring("social.".length()).replace('.', '/'));
	}

	private static boolean isLine(JsonNode text) {
		return text.isTextual() && text.asText().startsWith("{@general.prefix}");
	}

	private static boolean isBlock(JsonNode text) {
		return text.size() > 2 && text.get(0).asText().isBlank() && text.get(text.size() - 1).asText().isBlank();
	}

	private static boolean isScreen(JsonNode text) {
		int lines = text.size();

		return lines > 4
				&& text.get(0).asText().equals("{@general.header}") && text.get(1).asText().isEmpty()
				&& text.get(lines - 2).asText().isEmpty() && text.get(lines - 1).asText().equals("{@general.footer}");
	}

	private static JsonNode shipped() {
		try (InputStream file = SocialMessages.class.getClassLoader().getResourceAsStream("META-INF/semantica/en/social.json")) {
			return Config.json().mapper().readTree(file);
		} catch (IOException failure) {
			throw new IllegalStateException(failure);
		}
	}
}
