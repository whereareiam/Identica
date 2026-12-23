package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The body of the bot's answer.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExchangeAnswer {
	private int version;
	private @Nullable List<String> received;
	private @Nullable List<BotMessage> messages;
}
