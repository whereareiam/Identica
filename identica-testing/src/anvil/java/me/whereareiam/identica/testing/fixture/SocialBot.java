package me.whereareiam.identica.testing.fixture;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.connection.FakeBot;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * A platform's bot as a journey plays it: it asks the network for things in the name of a member and reads what the
 * network tells it.
 */
public final class SocialBot implements AutoCloseable {
	/** The member a journey's player links their account to. */
	public static final String MEMBER = "208118537224486912";
	public static final String MEMBER_NAME = "mossfern";
	private static final Duration PATIENCE = Duration.ofSeconds(30);

	private final FakeBot bot;

	private SocialBot(FakeBot bot) {
		this.bot = bot;
	}

	/**
	 * Starts a bot for Discord and connects running proxies to it.
	 *
	 * @param anvil running network, whose proxies run {@link Addon#SOCIAL}
	 * @param proxies names of the proxies
	 */
	public static SocialBot connectedTo(ScenarioContext anvil, String... proxies) {
		return connectedAs("discord", "Discord", anvil, proxies);
	}

	/**
	 * Starts a bot for a platform and connects running proxies to it next to those of other platforms, as an
	 * administrator does: in the addon's settings, followed by a reload.
	 *
	 * @param id the platform's id in the settings
	 * @param name what players read for it
	 * @param anvil running network, whose proxies run {@link Addon#SOCIAL}
	 * @param proxies names of the proxies
	 */
	public static SocialBot connectedAs(String id, String name, ScenarioContext anvil, String... proxies) {
		try {
			FakeBot bot = new FakeBot();
			String networkName = "Lantern on " + name;
			for (String proxy : proxies) {
				ProxyConfiguration.editGenerated(anvil, proxy, Addon.SOCIAL, "settings.yml", SocialSettings.class, settings -> {
					SocialSettings.Platform platform = new SocialSettings.Platform();
					platform.setName(name);
					platform.setNetworkName(networkName);
					platform.setEnabled(true);
					platform.setUrl(bot.address().toString());
					platform.setNetwork(FakeBot.NETWORK);
					platform.setKey(FakeBot.KEY_TEXT);
					settings.getPlatforms().put(id, platform);
				});
				Administrator.at(anvil, proxy).reloads();
			}
			await("the proxies to connect under the network's name", () -> bot.instances.size() == proxies.length && networkName.equals(bot.networkName));

			return new SocialBot(bot);
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not start the bot", failure);
		}
	}

	/**
	 * Asks for something in the name of {@link #MEMBER}, through whichever proxy asks for messages first, and returns
	 * the result.
	 *
	 * @param type name of the action in the protocol
	 * @param account the account it is about, or {@code null}
	 */
	public NetworkMessage asks(String type, UUID account) {
		return asks(request(type, account).build());
	}

	/**
	 * Asks for something and returns the result.
	 */
	public NetworkMessage asks(BotMessage message) {
		bot.toNetwork.add(message);
		return result(message);
	}

	/**
	 * Asks every proxy for the same thing, as a bot does for what only the player's own proxy can do, and returns what
	 * each of them says.
	 */
	public List<NetworkMessage> asksEveryProxy(String type, UUID account) {
		return asksEveryProxy(() -> request(type, account).build());
	}

	/**
	 * Asks every proxy for the same thing and returns what each of them says.
	 *
	 * @param message makes the message for one proxy, each with an id of its own
	 */
	public List<NetworkMessage> asksEveryProxy(Supplier<BotMessage> message) {
		List<BotMessage> messages = Stream.generate(message).limit(bot.instances.size()).toList();
		int next = 0;
		for (String instance : bot.instances)
			bot.toInstance.get(instance).add(messages.get(next++));

		return messages.stream().map(this::result).toList();
	}

	/**
	 * Answers a login question at the proxy that asked it.
	 *
	 * @param question what {@link #receives(String)} returned
	 * @param allow whether the member lets the player in
	 */
	public NetworkMessage answers(NetworkMessage question, boolean allow) {
		BotMessage answer = request("login.answer", null).question(question.getQuestion()).allow(allow).build();
		bot.toInstance.get(bot.senders.get(question.getId())).add(answer);

		return result(answer);
	}

	/**
	 * Waits until the network tells the bot something and returns it.
	 *
	 * @param type name of the message in the protocol
	 */
	public NetworkMessage receives(String type) {
		return receives(type, message -> message.getType().equals(type));
	}

	/**
	 * Starts a message in the name of {@link #MEMBER}.
	 */
	public static BotMessage.BotMessageBuilder request(String type, UUID account) {
		return BotMessage.builder()
				.id(UUID.randomUUID().toString())
				.type(type)
				.user(MEMBER)
				.userName(MEMBER_NAME)
				.account(account == null ? null : account.toString());
	}

	/** Stops the bot, as an outage does. */
	@Override
	public void close() {
		bot.close();
	}

	private NetworkMessage result(BotMessage message) {
		return receives("the result of " + message.getType(), received -> message.getId().equals(received.getRequest()));
	}

	private NetworkMessage receives(String what, Predicate<NetworkMessage> wanted) {
		Instant deadline = Instant.now().plus(PATIENCE);
		try {
			while (Instant.now().isBefore(deadline)) {
				NetworkMessage message = bot.fromNetwork.poll(100, TimeUnit.MILLISECONDS);
				if (message == null) continue;
				if (wanted.test(message)) return message;

				// Something the journey looks at later.
				bot.fromNetwork.add(message);
				TimeUnit.MILLISECONDS.sleep(10);
			}
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		}

		return fail("The bot never received " + what + "; it has " + bot.fromNetwork);
	}

	private static void await(String what, BooleanSupplier condition) {
		Instant deadline = Instant.now().plus(PATIENCE);
		while (!condition.getAsBoolean()) {
			if (Instant.now().isAfter(deadline)) fail("Waited in vain for " + what);
			try {
				TimeUnit.MILLISECONDS.sleep(50);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				fail("Interrupted waiting for " + what);
			}
		}
	}
}
