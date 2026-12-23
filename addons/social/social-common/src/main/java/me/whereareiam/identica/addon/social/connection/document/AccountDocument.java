package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * An account as the bot is told about it. Only the answer to showing accounts carries more than its id and name.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDocument {
	private String id;
	private String name;
	private @Nullable Boolean online;
	private @Nullable Long since;
	private @Nullable Long lastSeen;
	private @Nullable Long blockedSince;
	private @Nullable Boolean confirmation;
	private @Nullable Boolean confirmationAvailable;
	private @Nullable Boolean notices;
	private @Nullable Boolean passwordReset;
	private @Nullable Long linkedAt;

	/**
	 * Names an account and tells nothing else about it.
	 *
	 * @param uniqueId the account's id
	 * @param name the account's username
	 * @return the account
	 */
	public static @NotNull AccountDocument of(@NotNull UUID uniqueId, @NotNull String name) {
		return builder().id(uniqueId.toString()).name(name).build();
	}
}
