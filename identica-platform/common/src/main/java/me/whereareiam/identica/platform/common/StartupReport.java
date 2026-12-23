package me.whereareiam.identica.platform.common;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * What every platform prints about the outcome of Identica's startup. Exactly one of {@link #STARTED} and
 * {@link #FAILED} is printed before the proxy accepts connections, which the live journeys rely on.
 * <p>
 * These are constants instead of messages of a language file, and they hold no reference to a library, because the
 * libraries or the configuration may be what could not be loaded.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StartupReport {
	public static final String STARTED = "Identica started";
	public static final String FAILED = "Identica failed to start. Every connection is refused until the proxy is restarted with the problem fixed.";
	/**
	 * Printed before {@link #FAILED} when the libraries every installation needs could not be downloaded or loaded.
	 */
	public static final String LIBRARIES_FAILED = "Identica could not load its libraries. The proxy downloads them from the Maven repositories when it starts for the first time or after an update.";
}
