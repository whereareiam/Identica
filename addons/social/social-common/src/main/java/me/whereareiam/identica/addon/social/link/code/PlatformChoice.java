package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platform;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Lets a player choose where to link their account, among the platforms that can be reached. With one platform there is
 * nothing to choose.
 */
@RequiredArgsConstructor
public final class PlatformChoice {
	private final @NotNull Platforms platforms;
	private final @NotNull CodeIssue codes;
	private final @NotNull SocialMessages messages;
	private final @NotNull CommandButtons buttons;

	/**
	 * Goes on to the code when the platform is clear, and asks for it otherwise.
	 *
	 * @param player the player, who is logged in
	 * @param account their account
	 * @param chosen the id of the platform they chose, or {@code null} when they chose none yet
	 */
	public void start(@NotNull Identity player, @NotNull UUID account, @Nullable String chosen) {
		List<Platform> offered = platforms.enabled();
		Platform only = offered.size() == 1 ? offered.getFirst() : null;
		Platform platform = offered.stream().filter(one -> one.getId().equalsIgnoreCase(chosen)).findFirst().orElse(only);
		if (platform != null) {
			codes.start(player, account, platform);
			return;
		}

		List<Platform> reachable = offered.stream().filter(Platform::isReachable).toList();
		player.send(reachable.isEmpty() ? messages.link().platform().nowhere() : messages.link().platform().choose(Value.joined(options(reachable))));
	}

	private List<Value> options(List<Platform> reachable) {
		List<Value> options = new ArrayList<>();
		for (Platform platform : reachable) {
			if (!options.isEmpty()) options.add(Value.text("\n"));
			options.add(buttons.run(messages.link().platform().option(platform.getName()), "social-link", platform.getId()));
		}

		return options;
	}
}
