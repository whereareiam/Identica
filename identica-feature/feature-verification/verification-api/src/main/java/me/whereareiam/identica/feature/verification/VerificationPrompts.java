package me.whereareiam.identica.feature.verification;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.model.prompt.Prompt;

/**
 * What verification asks players for.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VerificationPrompts {
	/**
	 * The code that verifies a login or a protected action. Every step that asks for one shares it.
	 */
	public static final Prompt CODE = Prompt.builder()
			.id("verification:code")
			.field(Prompt.Field.of("code", Prompt.FieldType.CODE))
			.command("verification-confirm")
			.build();

	/**
	 * The first code of a method the player sets up.
	 */
	public static final Prompt ENROLLMENT_CODE = Prompt.builder()
			.id("verification:enrollment-code")
			.field(Prompt.Field.of("code", Prompt.FieldType.CODE))
			.command("verification-enroll-confirm")
			.build();
}
