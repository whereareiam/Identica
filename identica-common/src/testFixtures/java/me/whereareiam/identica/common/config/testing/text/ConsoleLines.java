package me.whereareiam.identica.common.config.testing.text;

import lombok.Getter;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.logging.LoggingHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * What Identica writes to the console during a test, until it is closed.
 */
@Getter
public final class ConsoleLines implements LoggingHelper, AutoCloseable {
	private final List<String> infos = new ArrayList<>();
	private final List<String> warnings = new ArrayList<>();

	/** Starts to listen. */
	public ConsoleLines() {
		Logger.init(this);
	}

	@Override
	public void info(String message, Object... objects) {
		infos.add(message.formatted(objects));
	}

	@Override
	public void warn(String message, Object... objects) {
		warnings.add(message.formatted(objects));
	}

	@Override
	public void severe(String message, Object... objects) {
		warnings.add(message.formatted(objects));
	}

	@Override
	public void debug(String message, Object... objects) {}

	@Override
	public void trace(String message, Object... objects) {}

	@Override
	public void close() {
		Logger.init(null);
	}
}
