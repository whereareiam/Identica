package me.whereareiam.identica.addon.dialogs.config.defaults;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.dialogs.config.DialogDocument;
import me.whereareiam.identica.addon.dialogs.text.DialogsMessages;

/**
 * The shipped {@code register-confirm} dialog, for Credential's prompt to repeat the new password,
 * {@code credential:repeat-password}.
 */
public class RegisterConfirmDialogDefaults implements DefaultsProvider<DialogDocument> {
	@Override
	public DialogDocument supply(DialogDocument dialog) {
		DialogsMessages.Repetition texts = DialogParts.TEXTS.repetition();
		return DialogParts.form(dialog, texts.greeting(), texts.instruction(), DialogParts.password(), texts.submit());
	}
}
