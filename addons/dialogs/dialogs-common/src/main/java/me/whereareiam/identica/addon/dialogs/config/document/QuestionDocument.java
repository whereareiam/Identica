package me.whereareiam.identica.addon.dialogs.config.document;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.DialogQuestion;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The {@code question} of a dialog: {@code errors}, and beside it a condition per name, such as
 * {@code prompt: credential:password}.
 */
@ToString
public class QuestionDocument {
	private static final Set<ConditionType> CONDITIONS =
			EnumSet.of(ConditionType.PROMPT, ConditionType.MESSAGE, ConditionType.SCENARIO, ConditionType.HOST);

	private final Map<String, OneOrSeveral> conditions = new LinkedHashMap<>();
	@Setter
	private @Nullable Map<String, OneOrSeveral> errors;

	/**
	 * Takes a condition.
	 *
	 * @param name   the condition's name
	 * @param values the values it accepts
	 */
	@JsonAnySetter
	public void condition(@NotNull String name, @NotNull OneOrSeveral values) {
		conditions.put(name, values);
	}

	@NotNull DialogQuestion toQuestion() {
		DialogQuestion.DialogQuestionBuilder question = DialogQuestion.builder().conditions(Conditions.read(conditions, CONDITIONS));
		Objects.requireNonNullElse(errors, Map.<String, OneOrSeveral>of()).forEach((group, texts) -> question.error(group, texts.getValues()));

		return question.build();
	}
}
