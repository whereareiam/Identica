package me.whereareiam.identica.addon.dialogs.config.defaults;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.dialogs.config.DialogDocument;
import me.whereareiam.identica.addon.dialogs.text.DialogsMessages;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The shipped {@code register} dialog, for Credential's prompt for a new password, {@code credential:new-password}.
 */
public class RegisterDialogDefaults implements DefaultsProvider<DialogDocument> {
	@Override
	public DialogDocument supply(DialogDocument dialog) {
		DialogsMessages.Registration texts = DialogParts.TEXTS.registration();
		DialogDocument form = DialogParts.form(dialog, texts.greeting(), texts.instruction(), DialogParts.password(), texts.submit());

		Map<String, String> answers = new LinkedHashMap<>();
		answers.put("credential.registration.mismatch", DialogParts.reference(texts.repeat().mismatch()));
		answers.put("credential.migration.mismatch", DialogParts.reference(texts.repeat().mismatch()));
		answers.put("credential.registration.no-pending", DialogParts.reference(texts.repeat().missing()));
		answers.put("credential.migration.no-pending", DialogParts.reference(texts.repeat().missing()));
		answers.put("credential.password.too-short", DialogParts.reference(texts.password().tooShort()));
		answers.put("credential.password.too-long", DialogParts.reference(texts.password().tooLong()));
		answers.put("credential.password.has-spaces", DialogParts.reference(texts.password().hasSpaces()));
		answers.put("credential.password.missing-upper", DialogParts.reference(texts.password().missing().upper()));
		answers.put("credential.password.missing-lower", DialogParts.reference(texts.password().missing().lower()));
		answers.put("credential.password.missing-number", DialogParts.reference(texts.password().missing().number()));
		answers.put("credential.password.missing-special", DialogParts.reference(texts.password().missing().special()));
		form.setAnswers(answers);

		return form;
	}
}
