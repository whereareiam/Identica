package me.whereareiam.identica.adapter.database.testing;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Base64;

/**
 * A certificate a test server proves itself with, issued by itself for the host name {@code localhost}, so it does
 * not hold for {@code 127.0.0.1}.
 *
 * @param store       the key store that holds the certificate and its key
 * @param certificate the certificate as PEM
 * @param key         the private key as PEM
 */
public record ServerCertificate(KeyStore store, String certificate, String key) {
	private static final String ALIAS = "server";
	private static final char[] PASSWORD = "identica".toCharArray();

	/**
	 * Creates a certificate with the JDK's {@code keytool}.
	 *
	 * @param directory an empty directory for its key store
	 */
	public static ServerCertificate create(Path directory) throws IOException, InterruptedException, GeneralSecurityException {
		Path file = directory.resolve("server.p12");
		Process keytool = new ProcessBuilder(
				Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
				"-genkeypair", "-alias", ALIAS, "-keyalg", "RSA", "-dname", "CN=localhost", "-ext", "san=dns:localhost",
				"-keystore", file.toString(), "-storetype", "PKCS12", "-storepass", new String(PASSWORD)
		).redirectErrorStream(true).start();
		String output = new String(keytool.getInputStream().readAllBytes());
		if (keytool.waitFor() != 0) throw new IOException("keytool failed: " + output);

		KeyStore store = KeyStore.getInstance("PKCS12");
		try (InputStream content = Files.newInputStream(file)) {
			store.load(content, PASSWORD);
		}

		return new ServerCertificate(
				store,
				pem("CERTIFICATE", store.getCertificate(ALIAS).getEncoded()),
				pem("PRIVATE KEY", store.getKey(ALIAS, PASSWORD).getEncoded())
		);
	}

	/**
	 * Writes a trust store that holds this certificate alone.
	 *
	 * @param file     the file to write
	 * @param password the password to protect it with
	 */
	public void writeTrustStore(Path file, String password) throws IOException, GeneralSecurityException {
		KeyStore trusted = KeyStore.getInstance("PKCS12");
		trusted.load(null, null);
		trusted.setCertificateEntry(ALIAS, store.getCertificate(ALIAS));
		try (OutputStream content = Files.newOutputStream(file)) {
			trusted.store(content, password.toCharArray());
		}
	}

	private static String pem(String type, byte[] content) {
		String lines = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(content);

		return "-----BEGIN " + type + "-----\n" + lines + "\n-----END " + type + "-----\n";
	}
}
