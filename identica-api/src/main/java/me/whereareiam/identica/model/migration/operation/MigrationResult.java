package me.whereareiam.identica.model.migration.operation;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import me.whereareiam.identica.type.migration.MigrationResultStatus;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.Nullable;

@Getter
@Builder
@ToString
public class MigrationResult {
	private MigrationResultStatus status;
	private @Nullable Message message;
}
