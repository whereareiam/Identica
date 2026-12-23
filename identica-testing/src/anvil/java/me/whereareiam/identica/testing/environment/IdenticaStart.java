package me.whereareiam.identica.testing.environment;

import lombok.RequiredArgsConstructor;
import me.whereareiam.anvil.api.process.type.RunningProxy;
import me.whereareiam.anvil.api.scenario.ScenarioAccess;
import me.whereareiam.anvil.api.scenario.extension.ScenarioHook;
import me.whereareiam.identica.platform.common.StartupReport;
import me.whereareiam.identica.testing.console.ConsoleLines;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * What a network expects of Identica's startup, checked before the first step of a journey. A proxy accepts players
 * only after Identica has reported how its startup ended, so the check reads the console and waits for nothing.
 */
@RequiredArgsConstructor
public enum IdenticaStart implements ScenarioHook {
	/** Identica started on every proxy. */
	SUCCEEDS(true),
	/** Identica refused to start on every proxy, for a reason of the journey's own. */
	FAILS(false);

	private static final Pattern LINE = Pattern.compile("^[>\\s]*\\[?\\d{2}:\\d{2}:\\d{2} \\[?(?<level>[A-Z]+)]:?(?<text>.*)$");
	private static final Set<String> PROBLEMS = Set.of("WARN", "WARNING", "ERROR", "SEVERE");

	/**
	 * How the first start without its libraries ended, by the proxy. Proxies of one name and platform share their
	 * downloaded libraries, so no later journey can start Identica on such a proxy either.
	 */
	private static final Map<String, String> WITHOUT_LIBRARIES = new ConcurrentHashMap<>();

	private final boolean started;

	@Override
	public void execute(@NotNull ScenarioAccess network) {
		network.processes().proxies().forEach(proxy -> check(network, proxy));
	}

	/**
	 * Expects that Identica started on one proxy, such as one the journey restarted.
	 *
	 * @param network running network
	 * @param proxy name of the proxy
	 */
	public static void succeeded(ScenarioAccess network, String proxy) {
		SUCCEEDS.check(network, network.processes().proxy(proxy));
	}

	/**
	 * Fails when an earlier journey of this run could not load Identica's libraries on such a proxy, before anything
	 * of the network starts.
	 *
	 * @param platform platform the proxies run on
	 * @param proxies names of the proxies
	 */
	static void requireLibraries(Platform platform, String... proxies) {
		for (String proxy : proxies) {
			String earlier = WITHOUT_LIBRARIES.get(libraries(platform, proxy));
			if (earlier != null)
				fail("Not started, because Identica could not load its libraries in an earlier journey of this run. " + earlier);
		}
	}

	private void check(ScenarioAccess network, RunningProxy proxy) {
		List<String> lines = ConsoleLines.fromStart(proxy.console()).lines();
		if (reports(lines, StartupReport.LIBRARIES_FAILED)) {
			String failure = failure(network, proxy, lines);
			WITHOUT_LIBRARIES.putIfAbsent(libraries(Platform.of(network, proxy.name()), proxy.name()), failure);
			fail(failure);
		}

		boolean actual = reports(lines, StartupReport.STARTED);
		if (actual == started) return;
		if (actual) fail("Identica started on " + proxy.name() + " of " + network.definition().name() + ", but the journey expects it to fail");

		fail(failure(network, proxy, lines));
	}

	private static boolean reports(List<String> lines, String report) {
		return lines.stream().anyMatch(line -> line.contains(report));
	}

	private static String libraries(Platform platform, String proxy) {
		return platform + "/" + proxy;
	}

	private static String failure(ScenarioAccess network, RunningProxy proxy, List<String> lines) {
		return "Identica did not start on " + proxy.name() + " of " + network.definition().name()
				+ ". The proxy reported:\n" + String.join("\n", problems(lines));
	}

	/**
	 * Returns the warnings and errors of a console with the exceptions below them, each once and without the time and
	 * the stack frames.
	 */
	private static Set<String> problems(List<String> lines) {
		Set<String> problems = new LinkedHashSet<>();
		boolean problem = false;
		for (String line : lines) {
			Matcher matcher = LINE.matcher(line);
			boolean first = matcher.matches();
			if (first) problem = PROBLEMS.contains(matcher.group("level"));
			if (!problem) continue;

			String text = first ? matcher.group("text") : line;
			if (!text.isBlank() && !isStackFrame(text)) problems.add(text.strip());
		}

		return problems;
	}

	private static boolean isStackFrame(String line) {
		return line.startsWith("\tat ") || line.startsWith("\t... ");
	}
}
