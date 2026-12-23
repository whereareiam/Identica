package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.With;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a network tells its bot: an id, a type and the fields that type has. Fields a type does not have are absent.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NetworkMessage {
	@With
	private String id;
	private String type;
	private @Nullable String user;
	private @Nullable AccountDocument account;

	// Logins
	private @Nullable String question;
	private @Nullable String reason;
	private @Nullable String address;
	private @Nullable Boolean newAddress;
	private @Nullable Long askedAt;
	private @Nullable Long at;
	private @Nullable Long expiresAt;

	// Results
	private @Nullable String request;
	private @Nullable String status;
	private @Nullable List<AccountDocument> accounts;
	private @Nullable String code;
	private @Nullable Boolean needsRecoveryCode;
	private @Nullable List<LinkDocument> links;
	private @Nullable String next;
}
