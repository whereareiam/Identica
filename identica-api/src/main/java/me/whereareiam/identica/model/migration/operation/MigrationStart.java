package me.whereareiam.identica.model.migration.operation;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import me.whereareiam.identica.type.migration.MigrationInitiator;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Getter
@Builder
@ToString
public class MigrationStart {
	private @Nullable UUID uniqueId;
	private @Nullable UUID connectionUniqueId;
	private @Nullable String targetProviderId;
	private @Nullable String username;
	private @Nullable String ip;
	private @Nullable Message kickMessage;
	private @Nullable MigrationInitiator initiator;
	private @Nullable UUID initiatorUniqueId;
}
