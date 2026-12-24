package me.whereareiam.identica.addon.dialogs.config.document;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.identica.addon.dialogs.model.LoadingScreenRule;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The file {@code settings}. Fields are not set until the file or the defaults set them, because Configura fills in
 * only fields that are not set.
 */
@Getter
@Setter
@ToString
public class SettingsDocument {
	private static final Set<ConditionType> CONDITIONS =
			EnumSet.of(ConditionType.SCENARIO, ConditionType.PROVIDER, ConditionType.HOST, ConditionType.SERVER);

	private @Nullable LoadingScreen loadingScreen;

	/**
	 * Returns whether and for which connections players are asked on the loading screen.
	 *
	 * @return the loading-screen rule; without one in the file, the loading screen is not used
	 * @throws IllegalArgumentException when it names a condition there is not
	 */
	public @NotNull LoadingScreenRule toLoadingScreen() {
		if (loadingScreen == null) return LoadingScreenRule.builder().enabled(false).build();

		return LoadingScreenRule.builder()
				.enabled(Boolean.TRUE.equals(loadingScreen.enabled))
				.conditions(Conditions.read(Objects.requireNonNullElse(loadingScreen.when, Map.of()), CONDITIONS))
				.build();
	}

	/**
	 * Asking players on the loading screen, before they enter any server's world. A player whose client has no
	 * dialogs, or whose question no dialog asks, answers on the step's server.
	 */
	@Getter
	@Setter
	@ToString
	public static class LoadingScreen {
		private @Nullable Boolean enabled;
		private @Nullable Map<String, OneOrSeveral> when;
	}
}
