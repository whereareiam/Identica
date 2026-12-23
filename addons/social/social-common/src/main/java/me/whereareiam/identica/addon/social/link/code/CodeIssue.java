package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platform;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.guard.OneTimeCode;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.InstantSource;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Shows a player the code with which they link their account.
 */
@RequiredArgsConstructor
public final class CodeIssue {
	private final @NotNull SocialMessages messages;
	private final @NotNull LinkStore links;
	private final @NotNull LinkCodeStore codes;
	private final @NotNull CodeWatch watch;
	private final @NotNull Platforms platforms;
	private final @NotNull Supplier<Duration> lifetime;
	private final @NotNull InstantSource clock;

	/**
	 * Shows a new code, unless the account is linked already or the platform's bot is away.
	 *
	 * @param player the player, who is logged in
	 * @param account their account
	 * @param platform the platform to link it to
	 */
	public void start(@NotNull Identity player, @NotNull UUID account, @NotNull Platform platform) {
		var link = links.find(account);
		if (link.isPresent()) {
			player.send(messages.link().refusal().already(link.get().getUserName(), platforms.nameOf(link.get().getPlatform())));
			return;
		}
		if (!platform.isReachable()) {
			player.send(messages.link().platform().unreachable(platform.getName()));
			return;
		}

		Duration works = lifetime.get();
		String code = codes.open(account, platform.getId(), clock.millis() + works.toMillis());
		watch.add(account, OneTimeCode.hash(code));

		Value copy = Value.linked(Value.nested(messages.link().code().copy()), Value.Link.copy(code));
		player.send(messages.link().code().message(platform.getName(), code, (int) Math.max(1, works.toMinutes()), copy));
	}
}
