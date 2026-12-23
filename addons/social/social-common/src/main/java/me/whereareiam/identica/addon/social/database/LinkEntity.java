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
 * An account linked to a member of a platform.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Table(LinkEntity.TABLE)
@Index(name = "identica_social_links_user_idx", columns = {"platform", "userId"})
public class LinkEntity {
	public static final String TABLE = "identica_social_links";

	@Id
	@References(table = AccountTable.NAME, column = AccountTable.KEY, onDelete = ReferentialAction.CASCADE)
	private UUID uniqueId;
	/** The platform's id in the settings, which may be gone from there. */
	@Length(32)
	private String platform;
	@Length(64)
	private String userId;
	/** The member's name when they linked, which the player confirmed in the game. */
	@Length(64)
	private String userName;
	private long linkedAt;
	/** Whether the member is told about logins. */
	private boolean notices;
	/** When the member blocked the account, or {@code null} when it is not blocked. */
	@Nullable
	private Long blockedAt;
}
