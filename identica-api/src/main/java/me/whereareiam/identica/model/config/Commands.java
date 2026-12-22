package me.whereareiam.identica.model.config;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * Core's command document: the definitions of the core commands and the behavior settings they
 * share.
 */
@Getter
@Setter
@ToString(callSuper = true)
public class Commands extends CommandCatalog {
	private @NotNull Behavior behavior;

	/**
	 * Configuration for command-specific behavior.
	 */
	@Getter
	@Setter
	@ToString
	public static class Behavior {
		private @NotNull Help help;
		private @NotNull Pagination pagination;
		private @NotNull Suggestions suggestions;
		private @NotNull Clear clear;
		private @NotNull Sessions sessions;
		private @NotNull Migration migration;
		/**
		 * Whether Velocity should register commands through Brigadier.
		 */
		private boolean useBrigadier;

		/**
		 * Configuration for help command behavior.
		 */
		@Getter
		@Setter
		@ToString
		public static class Help {
			/**
			 * Whether help entries should be sorted alphabetically.
			 */
			private boolean sortAlphabetically;
			/**
			 * Commands listed on one page of the help.
			 */
			private int commandsPerPage;
		}

		/**
		 * Configuration for the page line under the help and the list of sessions.
		 */
		@Getter
		@Setter
		@ToString
		public static class Pagination {
			/**
			 * Whether the line is shown when there is only one page.
			 */
			private boolean showIfOnePage;
			/**
			 * Whether the first page shows the arrow to the previous one.
			 */
			private boolean showPreviousOnFirst;
			/**
			 * Whether the last page shows the arrow to the next one.
			 */
			private boolean showNextOnLast;
		}

		/**
		 * Configuration for command suggestions.
		 */
		@Getter
		@Setter
		@ToString
		public static class Suggestions {
			/**
			 * Maximum number of player suggestions to return.
			 */
			private int playerLimit;
		}

		/**
		 * Configuration for clear command behavior.
		 */
		@Getter
		@Setter
		@ToString
		public static class Clear {
			/**
			 * Time window for confirming a clear request.
			 */
			private @NotNull Duration confirmTtl;
		}

		/**
		 * Configuration for session command behavior.
		 */
		@Getter
		@Setter
		@ToString
		public static class Sessions {
			/**
			 * Page size for session listings.
			 */
			private int listPageSize;
		}

		/**
		 * Configuration for migration command behavior.
		 */
		@Getter
		@Setter
		@ToString
		public static class Migration {
			/**
			 * Time window for confirming a migration request.
			 */
			private @NotNull Duration confirmTtl;
		}
	}
}
