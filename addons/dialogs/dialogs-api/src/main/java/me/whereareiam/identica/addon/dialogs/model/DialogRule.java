package me.whereareiam.identica.addon.dialogs.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Which dialog asks a question. Rules are tried in order when Identica asks a player something; the first whose
 * conditions all match decides.
 */
@Value
@Builder
public class DialogRule {
	/**
	 * Conditions by attribute name; each matches when the attribute has its value, ignoring case: {@code prompt}, what
	 * is asked, {@code message}, the key of one of the texts that ask, {@code scenario}, the player's pending scenario,
	 * and {@code host}, the hostname the player connected through. A condition on another attribute never matches.
	 */
	@NotNull @Singular("when") Map<String, String> when;
	/**
	 * ID of the dialog to show, or {@code null} to show none, which asks in chat.
	 */
	@Nullable String dialog;
}
