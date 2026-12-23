package me.whereareiam.identica.adapter.database.entity.attempt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.dialectica.entity.annotation.Id;
import me.whereareiam.dialectica.entity.annotation.Index;
import me.whereareiam.dialectica.entity.annotation.Length;
import me.whereareiam.dialectica.entity.annotation.Table;

import java.util.UUID;

/**
 * One counted try, such as a wrong code.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Table(AttemptEntity.TABLE)
@Index(name = "identica_attempts_subject_idx", columns = {"subject", "attemptedAt"})
@Index(name = "identica_attempts_expires_at_idx", columns = "expiresAt")
public class AttemptEntity {
	/** Name of the table. */
	public static final String TABLE = "identica_attempts";

	@Id
	private UUID attemptId;
	/** Hash of what was tried by whom. */
	@Length(64)
	private String subject;
	private long attemptedAt;
	private long expiresAt;
}
