package me.whereareiam.identica.addon.dialogs.config.defaults;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.dialogs.config.DialogDocument;
import me.whereareiam.identica.addon.dialogs.text.DialogsMessages;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The shipped {@code verification} dialog, for the prompt for a two-factor code, {@code verification:code}.
 */
public class VerificationDialogDefaults implements DefaultsProvider<DialogDocument> {
	@Override
	public DialogDocument supply(DialogDocument dialog) {
		DialogsMessages.Verification texts = DialogParts.TEXTS.verification();
		DialogDocument form = DialogParts.form(dialog, texts.greeting(), texts.instruction(), DialogParts.text("code", texts.code(), 32), texts.submit());

		Map<String, String> answers = new LinkedHashMap<>();
		answers.put("feature.verification.invalid-code", DialogParts.reference(texts.refused().wrongCode()));
		answers.put("feature.verification.no-pending", DialogParts.reference(texts.refused().nothingToConfirm()));
		form.setAnswers(answers);

		return form;
	}
}
