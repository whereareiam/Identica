package me.whereareiam.identica.addon.social.database;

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
 * One counted attempt, such as a wrong code. Attempts are in the database so that trying on another proxy or after a
 * restart does not start the count anew.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@Table(AttemptEntity.TABLE)
@Index(name = "identica_social_attempts_subject_idx", columns = {"subject", "at"})
@Index(name = "identica_social_attempts_at_idx", columns = "at")
public class AttemptEntity {
	public static final String TABLE = "identica_social_attempts";

	@Id
	private UUID attemptId;
	/** What was tried by whom, such as {@code link-code:123456789}. */
	@Length(128)
	private String subject;
	private long at;
}
