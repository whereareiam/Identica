package me.whereareiam.identica.addon.dialogs.rule;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.PendingScenarioService;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Picks the dialog that asks a player a question: the one the first rule whose conditions match names, if a file in
 * {@code dialogs/} defines it.
 */
@RequiredArgsConstructor
public final class DialogChooser {
	private final PendingScenarioService scenarios;
	private final Supplier<List<DialogRule>> rules;
	private final Supplier<Map<String, Dialog>> dialogs;

	/**
	 * Picks the dialog for a question.
	 *
	 * @param identity the player
	 * @param prompt   what the player is asked for
	 * @param messages the texts that ask
	 * @return the dialog's ID, or empty when no rule shows one or the dialog it names does not exist
	 */
	public @NotNull Optional<String> choose(@NotNull Identity identity, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		String dialog = RuleMatcher.first(rules.get(), attributes(identity, prompt, messages))
				.map(DialogRule::getDialog)
				.orElse(null);
		if (dialog == null || dialogs.get().containsKey(dialog)) return Optional.ofNullable(dialog);

		Logger.warn("A rule asks %s in the dialog %s, which no file in dialogs/ defines", prompt.getId(), dialog);

		return Optional.empty();
	}

	private Map<String, Set<String>> attributes(Identity identity, Prompt prompt, List<Message> messages) {
		Map<String, Set<String>> attributes = new HashMap<>();
		attributes.put(RuleMatcher.PROMPT, Set.of(prompt.getId()));
		attributes.put(RuleMatcher.MESSAGE, messages.stream().map(Message::getKey).collect(Collectors.toSet()));
		scenarios.find(identity.getUniqueId()).ifPresent(scenario -> attributes.put(RuleMatcher.SCENARIO, Set.of(scenario.name())));

		ConnectionIdentity.Origin origin = identity.getOrigin();
		if (origin != null) attributes.put(RuleMatcher.HOST, Set.of(origin.getHost()));

		return attributes;
	}
}
