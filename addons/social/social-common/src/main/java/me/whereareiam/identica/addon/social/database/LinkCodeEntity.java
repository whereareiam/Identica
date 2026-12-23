package me.whereareiam.identica.addon.social.database;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Index;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.Nullable;
import me.whereareiam.dialectica.entity.annotation.References;
import me.whereareiam.dialectica.entity.annotation.Table;
import me.whereareiam.dialectica.schema.type.ReferentialAction;
import me.whereareiam.identica.database.schema.AccountTable;

import java.util.UUID;

/**
 * A code a player was shown to link their account. A member who enters it claims it; the player then confirms the
 * member's name. It is in the database because the member's bot may ask another proxy than the player's.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Table(LinkCodeEntity.TABLE)
@Index(name = "identica_social_link_codes_account_idx", columns = "uniqueId")
public class LinkCodeEntity {
	public static final String TABLE = "identica_social_link_codes";

	@Id
	@Length(64)
	private String hash;
	@References(table = AccountTable.NAME, column = AccountTable.KEY, onDelete = ReferentialAction.CASCADE)
	private UUID uniqueId;
	/** The platform the player chose, the only one where the code works. */
	@Length(32)
	private String platform;
	private long expiresAt;
	@Nullable
	@Length(64)
	private String userId;
	@Nullable
	@Length(64)
	private String userName;
}
