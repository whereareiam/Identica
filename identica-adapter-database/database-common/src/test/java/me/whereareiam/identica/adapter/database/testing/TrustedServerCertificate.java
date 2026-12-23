package me.whereareiam.identica.adapter.database.testing;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * The server certificate Java trusts while {@code integrationTest} runs, for tests that verify a server.
 * <p>
 * Java reads the certificates it trusts once, at its first encrypted connection, and the client Testcontainers talks
 * to Docker with is earlier than any test. So the certificate is created and trusted when the test process starts.
 */
public final class TrustedServerCertificate implements LauncherSessionListener {
	private static final String SERVERS_PROPERTY = "identica.test.databaseServers";
	private static final String PASSWORD = "identica";
	private static ServerCertificate certificate;

	/**
	 * Returns the certificate Java trusts.
	 */
	public static ServerCertificate get() {
		if (certificate == null) throw new IllegalStateException("Only integrationTest has a trusted server certificate");

		return certificate;
	}

	@Override
	public void launcherSessionOpened(LauncherSession session) {
		if (!Boolean.getBoolean(SERVERS_PROPERTY)) return;

		try {
			Path directory = Files.createTempDirectory("identica-certificate-");
			certificate = ServerCertificate.create(directory);
			Path trustStore = directory.resolve("trusted.p12");
			certificate.writeTrustStore(trustStore, PASSWORD);
			// Java deletes them in reverse order, so the directory is empty by its turn.
			directory.toFile().deleteOnExit();
			try (Stream<Path> files = Files.list(directory)) {
				files.forEach(file -> file.toFile().deleteOnExit());
			}
			System.setProperty("javax.net.ssl.trustStore", trustStore.toString());
			System.setProperty("javax.net.ssl.trustStorePassword", PASSWORD);
		} catch (Exception e) {
			throw new IllegalStateException("Could not create the certificate the tests trust", e);
		}
	}
}
