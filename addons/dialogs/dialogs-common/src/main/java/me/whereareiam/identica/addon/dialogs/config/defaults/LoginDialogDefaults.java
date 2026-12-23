package me.whereareiam.identica.addon.dialogs.config.defaults;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.dialogs.config.DialogDocument;
import me.whereareiam.identica.addon.dialogs.text.DialogsMessages;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The shipped {@code login} dialog, for Credential's prompt for an account's password, {@code credential:password}.
 */
public class LoginDialogDefaults implements DefaultsProvider<DialogDocument> {
	@Override
	public DialogDocument supply(DialogDocument dialog) {
		DialogsMessages.Login texts = DialogParts.TEXTS.login();
		DialogDocument form = DialogParts.form(dialog, texts.greeting(), texts.instruction(), DialogParts.password(), texts.submit());

		Map<String, String> answers = new LinkedHashMap<>();
		answers.put("credential.login.invalid", DialogParts.reference(texts.refused().wrongPassword()));
		answers.put("credential.migration.password-invalid", DialogParts.reference(texts.refused().wrongPassword()));
		answers.put("credential.login.attempts-remaining", DialogParts.reference(texts.refused().attemptsRemaining(0)));
		answers.put("credential.registration.already-registered", DialogParts.reference(texts.refused().alreadyRegistered()));
		form.setAnswers(answers);

		return form;
	}
}
