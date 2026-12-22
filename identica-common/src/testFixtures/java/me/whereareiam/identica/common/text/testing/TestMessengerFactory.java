package me.whereareiam.identica.common.text.testing;

import lombok.Getter;
import me.whereareiam.identica.common.text.MessengerFactory;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.common.integration.Integration;
import me.whereareiam.keystone.platform.LanguageOptions;
import me.whereareiam.keystone.platform.MessengerBuilder;
import me.whereareiam.keystone.platform.format.AdventureV4Format;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Starts Keystone's messenger without a proxy: what is printed to the console is kept in {@link #getLog()}, and what
 * should happen later happens at once.
 */
public final class TestMessengerFactory implements MessengerFactory {
	@Getter
	private final List<String> log = new ArrayList<>();

	@Override
	public @NotNull Messenger<Actor, Component> create(
			@NotNull Semantica semantica,
			@NotNull TagPolicy tags,
			@NotNull Consumer<LanguageOptions> languages,
			@NotNull Function<Actor, Recipient> recipients
	) {
		return new Builder(recipients).semantica(semantica).policy(tags).languages(languages).build();
	}

	private final class Builder extends MessengerBuilder<Actor, Component, Builder> {
		private Builder(Function<Actor, Recipient> recipients) {
			super(recipients);
		}

		@Override
		protected @NotNull Platform platform() {
			return new Platform() {
				@Override
				public @NotNull Recipient console() {
					return new Console();
				}

				@Override
				public void log(@NotNull String line) {
					log.add(line);
				}

				@Override
				public void later(@NotNull Duration delay, @NotNull Runnable task) {
					task.run();
				}
			};
		}

		@Override
		protected @NotNull AdventureFormat format() {
			return new AdventureV4Format();
		}

		@Override
		protected @NotNull PlatformText<Component> text() {
			return PlatformText.ADVENTURE;
		}

		@Override
		protected @NotNull List<Integration> integrations() {
			return List.of();
		}

		@Override
		protected boolean present(@NotNull String plugin) {
			return false;
		}

		@Override
		protected @NotNull Builder self() {
			return this;
		}
	}

	private static final class Console implements Recipient {
		@Override
		public @NotNull String name() {
			return "Console";
		}

		@Override
		public @NotNull Optional<UUID> uniqueId() {
			return Optional.empty();
		}

		@Override
		public @NotNull Optional<Locale> clientLanguage() {
			return Optional.empty();
		}

		@Override
		public @NotNull Audience audience() {
			return Audience.empty();
		}

		@Override
		public boolean isConsole() {
			return true;
		}
	}
}
