package me.whereareiam.identica.addon.dialogs.condition;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.DialogCondition;
import me.whereareiam.identica.addon.dialogs.model.LoadingScreenRule;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.checkpoint.CheckpointRequest;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.pipeline.ScenarioContext;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compares conditions with what is known about a question or a connection. A condition on something unknown never
 * holds.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConditionMatcher {
	/**
	 * Tells whether the loading-screen rule asks a connection on the loading screen. Its conditions see what is known
	 * about the connection when its first step waits: the scenario, the provider, the host the player connected
	 * through and the server they intend to reach.
	 *
	 * @param rule    the loading-screen rule
	 * @param request the waiting step
	 * @return whether the connection is asked there
	 */
	public static boolean onLoadingScreen(@NotNull LoadingScreenRule rule, @NotNull CheckpointRequest request) {
		if (!rule.isEnabled()) return false;

		ScenarioContext context = request.getContext();
		Map<ConditionType, Set<String>> known = new EnumMap<>(ConditionType.class);
		known.put(ConditionType.SCENARIO, Set.of(request.getPipelineType().name()));

		ProviderContext provider = context.getProvider();
		if (provider != null && provider.getProviderId() != null) known.put(ConditionType.PROVIDER, Set.of(provider.getProviderId()));
		ConnectionIdentity.Origin origin = context.getIdentity().getOrigin();
		if (origin != null) known.put(ConditionType.HOST, Set.of(origin.getHost()));
		if (context.getIntendedServer() != null) known.put(ConditionType.SERVER, Set.of(context.getIntendedServer()));

		return matches(rule.getConditions(), known);
	}

	static boolean matches(@NotNull List<DialogCondition> conditions, @NotNull Map<ConditionType, Set<String>> known) {
		return conditions.stream().allMatch(condition -> condition.matches(known.getOrDefault(condition.getType(), Set.of())));
	}
}
