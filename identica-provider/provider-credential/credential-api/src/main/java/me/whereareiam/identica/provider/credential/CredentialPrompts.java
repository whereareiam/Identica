package me.whereareiam.identica.provider.credential;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.model.prompt.Prompt;

/**
 * What Credential asks players for.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CredentialPrompts {
	/**
	 * The password of the account.
	 */
	public static final Prompt PASSWORD = Prompt.builder()
			.id("credential:password")
			.field(Prompt.Field.of("password", Prompt.FieldType.SECRET))
			.command("login")
			.build();

	/**
	 * The password a new or moving account gets.
	 */
	public static final Prompt NEW_PASSWORD = Prompt.builder()
			.id("credential:new-password")
			.field(Prompt.Field.of("password", Prompt.FieldType.SECRET))
			.command("pass")
			.build();

	/**
	 * The new password once more.
	 */
	public static final Prompt REPEAT_PASSWORD = Prompt.builder()
			.id("credential:repeat-password")
			.field(Prompt.Field.of("password", Prompt.FieldType.SECRET))
			.command("passconfirm")
			.build();
}
