package me.whereareiam.identica.addon.dialogs.condition;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogCondition;
import me.whereareiam.identica.addon.dialogs.model.DialogQuestion;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.PendingScenarioService;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Picks the dialog that asks a player a question: of those whose conditions all hold, the one with the most, since it
 * was written for the narrower case. Of several with as many, the first by ID asks.
 */
@RequiredArgsConstructor
public final class DialogChooser {
	private static final Comparator<Dialog> NARROWEST = Comparator
			.comparingInt((Dialog dialog) -> conditions(dialog).size()).reversed()
			.thenComparing(Dialog::getId);

	private final PendingScenarioService scenarios;
	private final Supplier<Map<String, Dialog>> dialogs;

	/**
	 * Picks the dialog for a question.
	 *
	 * @param identity the player
	 * @param prompt   what the player is asked for
	 * @param messages the texts that ask
	 * @return the dialog's ID, or empty when no dialog asks the question
	 */
	public @NotNull Optional<String> choose(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		Map<ConditionType, Set<String>> known = known(identity, prompt, messages);

		return dialogs.get().values().stream()
				.filter(dialog -> !conditions(dialog).isEmpty() && ConditionMatcher.matches(conditions(dialog), known))
				.min(NARROWEST)
				.map(Dialog::getId);
	}

	private Map<ConditionType, Set<String>> known(Identity identity, Prompt prompt, List<Message> messages) {
		Map<ConditionType, Set<String>> known = new EnumMap<>(ConditionType.class);
		known.put(ConditionType.PROMPT, Set.of(prompt.getId()));
		known.put(ConditionType.MESSAGE, messages.stream().map(Message::getKey).collect(Collectors.toSet()));
		scenarios.find(identity.getUniqueId()).ifPresent(scenario -> known.put(ConditionType.SCENARIO, Set.of(scenario.name())));

		ConnectionIdentity.Origin origin = identity.getOrigin();
		if (origin != null) known.put(ConditionType.HOST, Set.of(origin.getHost()));

		return known;
	}

	private static List<DialogCondition> conditions(Dialog dialog) {
		DialogQuestion question = dialog.getQuestion();

		return question == null ? List.of() : question.getConditions();
	}
}
