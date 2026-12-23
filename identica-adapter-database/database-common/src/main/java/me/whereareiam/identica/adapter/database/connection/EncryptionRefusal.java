package me.whereareiam.identica.adapter.database.connection;

import me.whereareiam.identica.model.config.persistence.Persistence;
import me.whereareiam.identica.model.config.persistence.external.ExternalPersistence;
import me.whereareiam.identica.type.DatabaseEncryption;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;

/**
 * Recognises a database server that refuses connections that are not encrypted, by the codes it answers with: its
 * messages come in the language of the server.
 */
public final class EncryptionRefusal {
	/**
	 * What an administrator can do about it.
	 */
	public static final String ADVICE = "The database server refused the connection, which \"encryption\" in persistence.yml leaves unencrypted. "
			+ "If the server accepts only encrypted connections, set \"encryption\" to \"UNVERIFIED\" or \"VERIFIED\".";

	/**
	 * MySQL and MariaDB with {@code require_secure_transport}.
	 */
	private static final int SECURE_TRANSPORT_REQUIRED = 3159;

	/**
	 * PostgreSQL when no rule of its {@code pg_hba.conf} admits the connection. A wrong password has a code of its own.
	 */
	private static final String INVALID_AUTHORIZATION = "28000";

	/**
	 * Says whether a failure to connect probably comes from the connection not being encrypted.
	 *
	 * @param persistence the configuration the connection was opened with
	 * @param failure     the failure
	 */
	public static boolean isLikely(@NotNull Persistence persistence, @NotNull Throwable failure) {
		if (!(persistence instanceof ExternalPersistence external) || external.getEncryption() != DatabaseEncryption.NONE)
			return false;

		for (Throwable cause = failure; cause != null; cause = cause.getCause())
			if (cause instanceof SQLException refusal && isRefusal(external, refusal)) return true;

		return false;
	}

	private static boolean isRefusal(ExternalPersistence persistence, SQLException refusal) {
		return switch (persistence.getType()) {
			case MYSQL -> refusal.getErrorCode() == SECURE_TRANSPORT_REQUIRED;
			case POSTGRES -> INVALID_AUTHORIZATION.equals(refusal.getSQLState());
			case H2, SQLITE -> false;
		};
	}
}
