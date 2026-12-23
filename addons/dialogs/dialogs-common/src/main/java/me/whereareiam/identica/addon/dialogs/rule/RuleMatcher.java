package me.whereareiam.identica.addon.dialogs.rule;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import me.whereareiam.identica.addon.dialogs.model.LoadingScreenRule;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.checkpoint.CheckpointRequest;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.pipeline.ScenarioContext;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Picks the rule that decides: the first whose conditions all match the attributes of a question and its player.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RuleMatcher {
	/**
	 * Attribute of what is asked.
	 */
	static final String PROMPT = "prompt";
	/**
	 * Attribute of the keys of the texts that ask.
	 */
	static final String MESSAGE = "message";
	/**
	 * Attribute of the player's pending scenario.
	 */
	static final String SCENARIO = "scenario";
	/**
	 * Attribute of the hostname the player connected through.
	 */
	static final String HOST = "host";

	/**
	 * Tells whether the loading-screen rule asks a connection on the loading screen. Its conditions see what is known
	 * about the connection when its first step waits: the {@code scenario}, the {@code provider}, the {@code host} the
	 * player connected through and the {@code server} they intend to reach.
	 *
	 * @param rule    the loading-screen rule
	 * @param request the waiting step
	 * @return whether the connection is asked there
	 */
	public static boolean onLoadingScreen(@NotNull LoadingScreenRule rule, @NotNull CheckpointRequest request) {
		if (!rule.isEnabled()) return false;

		ScenarioContext context = request.getContext();
		Map<String, Set<String>> attributes = new HashMap<>();
		attributes.put(SCENARIO, Set.of(request.getPipelineType().name()));
		ProviderContext provider = context.getProvider();
		if (provider != null && provider.getProviderId() != null) attributes.put("provider", Set.of(provider.getProviderId()));
		ConnectionIdentity.Origin origin = context.getIdentity().getOrigin();
		if (origin != null) attributes.put(HOST, Set.of(origin.getHost()));
		if (context.getIntendedServer() != null) attributes.put("server", Set.of(context.getIntendedServer()));

		return matches(rule.getWhen(), attributes);
	}

	static @NotNull Optional<DialogRule> first(@NotNull List<DialogRule> rules, @NotNull Map<String, Set<String>> attributes) {
		return rules.stream()
				.filter(rule -> matches(rule.getWhen(), attributes))
				.findFirst();
	}

	private static boolean matches(Map<String, String> conditions, Map<String, Set<String>> attributes) {
		return conditions.entrySet().stream()
				.allMatch(condition -> attributes.getOrDefault(condition.getKey(), Set.of()).stream().anyMatch(condition.getValue()::equalsIgnoreCase));
	}
}
