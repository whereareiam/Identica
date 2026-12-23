package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * The body of a request to the bot.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExchangeRequest {
	private int version;
	/** What the network calls itself, for people to read. */
	private String networkName;
	private String instance;
	private String run;
	private int wait;
	private List<String> received;
	private List<NetworkMessage> messages;
}
