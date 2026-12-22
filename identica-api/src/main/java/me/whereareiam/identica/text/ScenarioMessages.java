package me.whereareiam.identica.text;

import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why an authentication, a registration or a migration cannot go on. Each text takes the scenario it happened in, so a
 * translation can word one differently for each with {@code {scenario, select, REGISTRATION {...} other {...}}}.
 */
@Messages("login.progress")
public interface ScenarioMessages {
	/**
	 * The player took too long.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>Your time for {scenario, select, REGISTRATION {registration} MIGRATION {migration} other {authentication}} ran out.</white>",
			"<white>Reconnect to try again.</white>",
			"",
			"{@general.footer}"
	})
	Message expired(PipelineType scenario);

	/**
	 * The scenario could not be completed.
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} could not be completed.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message failed(PipelineType scenario);

	/**
	 * The server the scenario sends the player to does not exist. The text for any connection is shown unless this one
	 * says something else.
	 */
	@Default("{@login.connection.missing-server}")
	Message missingServer(PipelineType scenario);

	/**
	 * Returns the texts about a part of the pipeline that ended too early.
	 */
	Pipeline pipeline();

	/**
	 * Returns the texts about what the provider did not give.
	 */
	Provider provider();

	/**
	 * Returns the texts about a missing account.
	 */
	Account account();

	/**
	 * Returns the texts about a missing session.
	 */
	Session session();

	/**
	 * Returns the texts about a journey that could not run.
	 */
	Journey journey();

	/**
	 * A part of the pipeline that ended without what the next one needs.
	 */
	interface Pipeline {
		/**
		 * The scenario ended without completing.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} pipeline incomplete.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message incomplete(PipelineType scenario);

		/**
		 * Preparing the connection left nothing to go on with.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Connection setup did not produce a context.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message contextMissing(PipelineType scenario);

		/**
		 * Finding out who the player is gave no result.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} journey could not continue.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message identityMissing(PipelineType scenario);

		/**
		 * Checking the policies gave no result.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} journey could not continue.</white>",
				"<white>Policy stage did not return a result.</white>",
				"",
				"{@general.footer}"
		})
		Message policyMissing(PipelineType scenario);

		/**
		 * Finishing the scenario gave no result.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Finalization did not return a result.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message finalizeMissing(PipelineType scenario);
	}

	/**
	 * What the provider did not give.
	 */
	interface Provider {
		/**
		 * The provider gave no profile.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to load provider profile.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message profileMissing(PipelineType scenario);

		/**
		 * The provider could not be checked.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to validate provider.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message validationMissing(PipelineType scenario);

		/**
		 * The provider could not be linked to the account.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to link provider.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message linkMissing(PipelineType scenario);
	}

	/**
	 * What is missing about the account.
	 */
	interface Account {
		/**
		 * The account was not found.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Account data is missing.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message missing(PipelineType scenario);

		/**
		 * The account could not be reviewed.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to review account.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message reviewMissing(PipelineType scenario);

		/**
		 * Whether the account is new could not be decided.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to verify account status.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message statusMissing(PipelineType scenario);

		/**
		 * The account could not be created.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to create account.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message creationMissing(PipelineType scenario);
	}

	/**
	 * What is missing about the session.
	 */
	interface Session {
		/**
		 * The session step gave no result.
		 */
		@Default("{@login.progress.pipeline.identity-missing}")
		Message missing(PipelineType scenario);

		/**
		 * No session was built.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Unable to build a session.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message buildMissing(PipelineType scenario);
	}

	/**
	 * A journey that could not run its steps.
	 */
	interface Journey {
		/**
		 * The journey gave no result.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Journey did not return a result.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message resultMissing(PipelineType scenario);

		/**
		 * The journey had nothing to start from.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Journey could not start.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message contextMissing(PipelineType scenario);

		/**
		 * No journey was planned.
		 */
		@Default("{@login.progress.journey.context-missing}")
		Message planMissing(PipelineType scenario);

		/**
		 * A stage that has to complete did not.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Journey stage pipeline incomplete.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message stageIncomplete(PipelineType scenario);

		/**
		 * A step gave no result.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Journey step returned no status.</white>",
				"<white>Please contact a server administrator.</white>",
				"",
				"{@general.footer}"
		})
		Message stepWithoutStatus(PipelineType scenario);
	}
}
