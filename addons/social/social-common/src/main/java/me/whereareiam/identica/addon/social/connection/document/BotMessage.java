package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * What the bot asks of a network: an id, a type and the fields that type has. Nothing in it is trusted beyond its
 * signature: a field can be missing or make no sense.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BotMessage {
	private @Nullable String id;
	private @Nullable String type;
	private @Nullable String user;
	private @Nullable String userName;
	private @Nullable String account;
	private @Nullable String code;
	private @Nullable Boolean on;
	private @Nullable String question;
	private @Nullable Boolean allow;
	private @Nullable String after;
	private @Nullable Integer limit;
}
