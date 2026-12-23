package me.whereareiam.identica.addon.social.database;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.References;
import me.whereareiam.dialectica.entity.annotation.Table;
import me.whereareiam.dialectica.schema.type.ReferentialAction;
import me.whereareiam.identica.database.schema.AccountTable;

import java.util.UUID;

/**
 * The code with which an account's password may be replaced. An account has one at most, so a new one makes the
 * earlier one worthless.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Table(PasswordResetEntity.TABLE)
public class PasswordResetEntity {
	public static final String TABLE = "identica_social_password_resets";

	@Id
	@References(table = AccountTable.NAME, column = AccountTable.KEY, onDelete = ReferentialAction.CASCADE)
	private UUID uniqueId;
	@Length(64)
	private String hash;
	private long expiresAt;
	/** Whether a recovery code was given as well, which must not be asked for again when the password is refused. */
	private boolean recovered;
}
