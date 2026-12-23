package me.whereareiam.identica.addon.social.connection.platform;

import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.FakeBot;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.document.AccountDocument;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.logging.LoggingHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.InstantSource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("The platforms of the settings")
class PlatformsTest {
	private final LoggingHelper logger = mock(LoggingHelper.class);
	private final Platforms platforms = new Platforms(() -> "proxy-1", InstantSource.system(), logger);
	private final BlockingQueue<String> asked = new LinkedBlockingQueue<>();

	@AfterEach
	void close() {
		platforms.close();
	}

	@DisplayName("Have a bot each, which hears of its own members only, is known by its platform and reads the network's name there")
	@Test
	void keepsBotsApart() throws IOException, InterruptedException {
		try (FakeBot discord = new FakeBot(); FakeBot telegram = new FakeBot()) {
			Map<String, SocialSettings.Platform> settings = new LinkedHashMap<>();
			settings.put("discord", platform("Discord", discord));
			settings.put("telegram", platform("Telegram", telegram));
			platforms.connect(settings, (platform, message) -> asked.add(platform));

			new NetworkNews(platforms, InstantSource.system()).linkCreated(new Member("telegram", "42"), AccountDocument.builder().build());
			telegram.toNetwork.add(BotMessage.builder().id("a").type("account.show").build());

			assertEquals("42", telegram.fromNetwork.poll(10, TimeUnit.SECONDS).getUser());
			assertEquals("telegram", asked.poll(10, TimeUnit.SECONDS));
			assertEquals("Lantern on Telegram", telegram.networkName);
			assertNull(discord.fromNetwork.poll(300, TimeUnit.MILLISECONDS));
		}
	}

	@DisplayName("Go with the settings, while links that name a gone one still find a name for it")
	@Test
	void followTheSettings() {
		platforms.connect(Map.of("discord", disabled("Discord")), (platform, message) -> {
		});
		assertEquals("Discord", platforms.nameOf("discord"));
		assertTrue(platforms.enabled().isEmpty());

		platforms.connect(Map.of(), (platform, message) -> {
		});
		assertEquals("discord", platforms.nameOf("discord"));
		assertFalse(platforms.isReachable("discord"));
	}

	@DisplayName("Need an id that fits into a link")
	@Test
	void refusesAnId() {
		platforms.connect(Map.of("My Discord", disabled("Discord")), (platform, message) -> {
		});

		assertEquals(List.of(), platforms.enabled());
		assertTrue(platforms.find("My Discord").isEmpty());
		verify(logger).severe(anyString(), eq("My Discord"));
	}

	private static SocialSettings.Platform disabled(String name) {
		SocialSettings.Platform settings = new SocialSettings.Platform();
		settings.setName(name);

		return settings;
	}

	private static SocialSettings.Platform platform(String name, FakeBot bot) {
		SocialSettings.Platform settings = disabled(name);
		settings.setEnabled(true);
		settings.setUrl(bot.address().toString());
		settings.setNetworkName("Lantern on " + name);
		settings.setNetwork(FakeBot.NETWORK);
		settings.setKey(FakeBot.KEY_TEXT);

		return settings;
	}
}
