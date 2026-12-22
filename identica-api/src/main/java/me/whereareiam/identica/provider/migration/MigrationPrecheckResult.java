package me.whereareiam.identica.provider.migration;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.Nullable;

@Getter
@Builder
@ToString
public class MigrationPrecheckResult {
	private boolean allowed;
	private @Nullable Message message;
	private @Nullable Message kickMessage;

	public static MigrationPrecheckResult allow() {
		return MigrationPrecheckResult.builder()
				.allowed(true)
				.build();
	}

	public static MigrationPrecheckResult allow(@Nullable Message kickMessage) {
		return MigrationPrecheckResult.builder()
				.allowed(true)
				.kickMessage(kickMessage)
				.build();
	}

	public static MigrationPrecheckResult deny(@Nullable Message message) {
		return MigrationPrecheckResult.builder()
				.allowed(false)
				.message(message)
				.build();
	}
}
