package me.whereareiam.identica.testing.environment;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Providers the test network installs, with the priority and entrypoint host it gives them. Premium outranks
 * Credential, as the installation guide recommends for mixed setups. Example is the provider the developer
 * documentation builds; it ranks last.
 */
@Getter
@RequiredArgsConstructor
public enum Provider {
	PREMIUM("premium", "Premium", 200, "premium.identica.test"),
	CREDENTIAL("credential", "Credential", 100, "credential.identica.test"),
	EXAMPLE("example", "Example", 50, "example.identica.test");

	private final String id;
	private final String displayName;
	private final int priority;
	private final String entrypoint;

	/**
	 * Returns the provider's folder inside Identica's data directory.
	 */
	public String getDirectory() {
		return "providers/" + displayName;
	}
}
