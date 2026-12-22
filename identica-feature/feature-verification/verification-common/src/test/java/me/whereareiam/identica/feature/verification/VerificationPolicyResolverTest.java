package me.whereareiam.identica.feature.verification;

import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.config.provider.VerificationProvidersProvider;
import me.whereareiam.identica.feature.verification.model.VerificationMethodDescriptor;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.model.config.provider.Providers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Which methods apply at a provider when the settings do not list them.
 */
@DisplayName("Verification Policy Resolver")
class VerificationPolicyResolverTest {
	private final VerificationSettings settings = new VerificationDefaults().supply(new VerificationSettings());
	private final VerificationRegistry methods = mock(VerificationRegistry.class);
	private final VerificationProvidersProvider providers = mock(VerificationProvidersProvider.class);
	private final VerificationPolicyResolver resolver = new VerificationPolicyResolver(providers, () -> settings, methods);

	@BeforeEach
	void noProviderOverrides() {
		Providers document = new Providers();
		document.setProviders(List.of());
		when(providers.get()).thenReturn(document);
	}

	@Test
	@DisplayName("Offers a method an addon registered with the provider's own policy")
	void offersAnAddonsMethod() {
		settings.getDefaults().setRequired(true);
		register("example", false);

		VerificationPolicyResolver.ResolvedMethodPolicy policy = resolver.resolveMethodPolicy("credential", "example");

		assertNotNull(policy);
		assertTrue(policy.enabled());
		assertTrue(policy.required());
	}

	@Test
	@DisplayName("Leaves out a built-in method and an unknown one the settings do not list")
	void leavesOutTheRest() {
		register("other", true);

		assertNull(resolver.resolveMethodPolicy("credential", "other"));
		assertNull(resolver.resolveMethodPolicy("credential", "missing"));
	}

	private void register(String methodId, boolean builtIn) {
		VerificationMethod method = mock(VerificationMethod.class);
		when(method.descriptor()).thenReturn(VerificationMethodDescriptor.builder().id(methodId).builtIn(builtIn).build());
		when(methods.find(methodId)).thenReturn(Optional.of(method));
	}
}
