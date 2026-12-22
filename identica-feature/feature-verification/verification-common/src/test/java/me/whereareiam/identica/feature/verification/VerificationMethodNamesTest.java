package me.whereareiam.identica.feature.verification;

import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Verification Method Names")
class VerificationMethodNamesTest {
	private final VerificationRegistry methods = mock(VerificationRegistry.class);
	private final VerificationMethodNames names = new VerificationMethodNames(methods);

	@DisplayName("Names a method by its display name")
	@Test
	void usesTheDisplayName() {
		register("Authenticator App");

		assertEquals("Authenticator App", names.of("totp"));
	}

	@DisplayName("Names a method without a display name, and one that is not registered, by its ID")
	@Test
	void fallsBackToTheId() {
		register(" ");

		assertEquals("totp", names.of("totp"));
		assertEquals("mail", names.of("mail"));
	}

	@DisplayName("Names no method with an empty text")
	@Test
	void namesNoMethod() {
		assertEquals("", names.of(null));
		assertEquals("", names.of(" "));
	}

	private void register(String displayName) {
		VerificationMethod method = mock(VerificationMethod.class);
		when(method.descriptor()).thenReturn(VerificationMethodDescriptor.builder().id("totp").displayName(displayName).build());
		when(methods.find("totp")).thenReturn(Optional.of(method));
	}
}
