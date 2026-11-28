package me.whereareiam.identica.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.commandant.model.message.ExceptionMessages;
import me.whereareiam.identica.model.config.type.DateTimePattern;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Root message configuration model.
 */
@Getter
@Setter
@ToString
public class Messages implements MessageDocument {
	private @NotNull String prefix;
	private @NotNull Format format;
	private @NotNull Commands commands;
	private @NotNull Providers providers;
	private @NotNull Engine engine;
	private @NotNull Routing routing;
	private @NotNull Scenarios scenarios;

	@Getter
	@Setter
	@ToString
	public static class Format {
		private @NotNull Temporal temporal;

		@Getter
		@Setter
		@ToString
		public static class Temporal {
			/**
			 * Formatter pattern used for date-only placeholders.
			 */
			@JsonProperty("date")
			private @NotNull DateTimePattern date;

			/**
			 * Formatter pattern used for date-time placeholders.
			 */
			@JsonProperty("dateTime")
			private @NotNull DateTimePattern dateTime;
		}
	}

	@Getter
	@Setter
	@ToString
	public static class Commands {
		private @NotNull String currentSessionRequired;
		private @NotNull ExceptionMessages exceptions;
		private @NotNull Pagination pagination;
		private @NotNull Help help;
		private @NotNull Enroll enroll;
		private @NotNull Availability availability;

		private @NotNull Migration migration;
		private @NotNull Reload reload;
		private @NotNull Admin admin;

		/**
		 * The help of {@code /identica help}, built by Commandant from these texts.
		 */
		@Getter
		@Setter
		@ToString
		public static class Help {
			/**
			 * Lines above the commands; {@code {host}}.
			 */
			private @NotNull List<String> title;

			/**
			 * One command; {@code {command}}, {@code {arguments}} (empty or starting with a space),
			 * {@code {description}}.
			 */
			private @NotNull String command;

			/**
			 * A required argument; {@code {name}}. Also the syntax shown when a command is typed wrongly.
			 */
			private @NotNull String argument;

			/**
			 * An optional argument; {@code {name}}. Also the syntax shown when a command is typed wrongly.
			 */
			private @NotNull String optionalArgument;

			/**
			 * Instead of the commands when a page has none.
			 */
			private @NotNull String empty;

			/**
			 * Commands on one page.
			 */
			private int commandsPerPage;
		}

		/**
		 * The page line of the help and of the lists that have pages.
		 */
		@Getter
		@Setter
		@ToString
		public static class Pagination {
			/**
			 * The line; {@code {current}}, {@code {max}}, and {@code {previous}} and {@code {next}}, the arrows or
			 * nothing.
			 */
			private @NotNull String line;

			/**
			 * The arrow to the previous page, which opens it when clicked; {@code {page}}.
			 */
			private @NotNull String previous;

			/**
			 * The arrow to the next page, which opens it when clicked; {@code {page}}.
			 */
			private @NotNull String next;

			/**
			 * Whether the line is shown when everything fits on one page.
			 */
			private boolean showIfOnePage;

			/**
			 * Whether the previous arrow is shown on the first page.
			 */
			private boolean showPreviousOnFirst;

			/**
			 * Whether the next arrow is shown on the last page.
			 */
			private boolean showNextOnLast;
		}

		/**
		 * Configuration for enroll command messages.
		 */
		@Getter
		@Setter
		@ToString
		public static class Enroll {
			/**
			 * Message shown when no pending enrollment is found.
			 */
			private @NotNull String noPending;

			/**
			 * Message shown when enrollment completes successfully.
			 */
			private @NotNull String completed;
		}

		/**
		 * Configuration for username availability command messages.
		 */
		@Getter
		@Setter
		@ToString
		public static class Availability {
			/**
			 * Username availability messages.
			 */
			private @NotNull Username username;

			/**
			 * Configuration for username availability responses.
			 */
			@Getter
			@Setter
			@ToString
			public static class Username {
				/**
				 * Message shown when the username is available.
				 */
				private @NotNull String free;

				/**
				 * Message shown when the username is already taken.
				 */
				private @NotNull String taken;
			}
		}

		/**
		 * Configuration for migration command messages.
		 */
		@Getter
		@Setter
		@ToString
		public static class Migration {
			private @NotNull Listing list;
			private @NotNull Links links;
			private @NotNull Start start;
			private @NotNull Cancel cancel;
			private @NotNull Primary primary;
			private @NotNull Drop drop;
			private @NotNull String targetNotFound;
			/**
			 * Message shown when migration is locked due to a username conflict.
			 */
			private @NotNull String locked;

			@Getter
			@Setter
			@ToString
			public static class Listing {
				/**
				 * Lines shown in migration list output.
				 * Placeholders:
				 * - {entries}
				 */
				private @NotNull List<String> body;

				/**
				 * Entry format for a single provider link in list output.
				 * Placeholders:
				 * - {providerId}
				 * - {providerName}
				 * - {primary}
				 */
				private @NotNull EntryFormat entry;
			}

			@Getter
			@Setter
			@ToString
			public static class Links {
				private @NotNull String noLinks;
				private @NotNull String notLinked;
			}

			@Getter
			@Setter
			@ToString
			public static class Start {
				private @NotNull String pendingExists;
				private @NotNull String started;
				private @NotNull String providerUnsupported;
				private @NotNull String providerUnavailable;
			}

			@Getter
			@Setter
			@ToString
			public static class Cancel {
				private @NotNull String cancelled;
				private @NotNull String noPending;
			}

			@Getter
			@Setter
			@ToString
			public static class Primary {
				private @NotNull String set;
				private @NotNull String alreadyPrimary;
			}

			@Getter
			@Setter
			@ToString
			public static class Drop {
				private @NotNull String dropped;
				private @NotNull String primaryDenied;
				private @NotNull String lastLinkDenied;
			}
		}

		@Getter
		@Setter
		@ToString
		public static class Admin {
			private @NotNull Clear clear;
			private @NotNull Delete delete;
			private @NotNull Reservation reservation;
			private @NotNull Sessions sessions;
			private @NotNull Username username;

			@Getter
			@Setter
			@ToString
			public static class Clear {
				/**
				 * Confirmation message shown before clearing.
				 * Placeholders:
				 * - {prefix}: The global message prefix
				 * - {target}: Provided input
				 * - {scope}: clear scope (cache/all)
				 * - {uniqueId}: Identica UUID
				 */
				private @NotNull List<String> confirm;

				/**
				 * Message shown when no pending clear exists.
				 */
				private @NotNull String noPending;

				/**
				 * Message shown when pending clear expired.
				 */
				private @NotNull String expired;

				/**
				 * Message shown when clear is cancelled.
				 */
				private @NotNull String cancelled;

				/**
				 * Message shown when no account could be resolved.
				 */
				private @NotNull String notFound;

				private @NotNull Multiple multiple;

				/**
				 * Message shown on successful clear.
				 * Placeholders:
				 * - {scope}
				 * - {uniqueId}
				 */
				private @NotNull String success;

				/**
				 * Message shown when a clear fails.
				 * Placeholders:
				 * - {error}
				 */
				private @NotNull String error;

				/**
				 * Message sent to the target when disconnected.
				 */
				private @NotNull List<String> disconnect;

				@Getter
				@Setter
				@ToString
				public static class Multiple {
					/**
					 * Lines shown before listing matches.
					 * Placeholders:
					 * - {target}
					 * - {count}
					 * - {entries}
					 */
					private @NotNull List<String> body;

					/**
					 * Entry formats for each match.
					 * Placeholders:
					 * - {username}
					 * - {uniqueId}
					 * - {command}
					 */
					private @NotNull EntryFormat entry;
				}
			}

			@Getter
			@Setter
			@ToString
			public static class Delete {
				/**
				 * Confirmation message shown before deleting.
				 * Placeholders:
				 * - {target}
				 * - {uniqueId}
				 */
				private @NotNull List<String> confirm;

				/**
				 * Message shown when no pending delete exists.
				 */
				private @NotNull String noPending;

				/**
				 * Message shown when pending delete expired.
				 */
				private @NotNull String expired;

				/**
				 * Message shown when delete is cancelled.
				 */
				private @NotNull String cancelled;

				/**
				 * Message shown when no account could be resolved.
				 */
				private @NotNull String notFound;

				private @NotNull Clear.Multiple multiple;

				/**
				 * Message shown on successful delete.
				 * Placeholders:
				 * - {uniqueId}
				 */
				private @NotNull String success;

				/**
				 * Message shown when a delete fails.
				 * Placeholders:
				 * - {error}
				 */
				private @NotNull String error;

				/**
				 * Message sent to the target when disconnected.
				 */
				private @NotNull List<String> disconnect;
			}

			@Getter
			@Setter
			@ToString
			public static class Reservation {
				private @NotNull String set;
				private @NotNull String info;
				private @NotNull String deleted;
				private @NotNull String notFound;
				private @NotNull String invalidKey;
			}

			/**
			 * Messages of the username admin commands.
			 */
			@Getter
			@Setter
			@ToString
			public static class Username {
				private @NotNull Duplicates duplicates;
				private @NotNull Rename rename;

				/**
				 * Messages of renaming an account by hand.
				 */
				@Getter
				@Setter
				@ToString
				public static class Rename {
					/**
					 * Message shown when no account matches the target.
					 * Placeholders:
					 * - {target}
					 */
					private @NotNull String notFound;

					/**
					 * Lines shown when several accounts match the target, to pick one by its UUID.
					 */
					private @NotNull Clear.Multiple multiple;

					/**
					 * Message shown when the new username is not one Minecraft allows.
					 * Placeholders:
					 * - {username}
					 */
					private @NotNull String invalid;

					/**
					 * Message shown when another account holds the new username.
					 * Placeholders:
					 * - {username}
					 * - {holder}: the UUID of the account that holds it
					 */
					private @NotNull String taken;

					/**
					 * Message shown when the account was renamed.
					 * Placeholders:
					 * - {previous}: the account's username before
					 * - {username}: the account's new username
					 * - {uniqueId}
					 */
					private @NotNull String success;
				}

				/**
				 * Messages of the listing of accounts that share a username without regard to case.
				 */
				@Getter
				@Setter
				@ToString
				public static class Duplicates {
					/**
					 * Lines of the listing.
					 * Placeholders:
					 * - {entries}
					 * - {count}: the number of shared usernames
					 */
					private @NotNull List<String> body;

					/**
					 * Line that starts the accounts of one shared username.
					 * Placeholders:
					 * - {username}: the shared username in lower case
					 * - {count}: the number of accounts
					 */
					private @NotNull String group;

					/**
					 * Line of one account of a shared username.
					 * Placeholders:
					 * - {username}
					 * - {uniqueId}
					 * - {providers}: the providers the account is linked to
					 * - {lastSeen}
					 */
					private @NotNull String entry;

					/**
					 * Message shown when no two accounts share a username.
					 */
					private @NotNull String empty;
				}
			}

			@Getter
			@Setter
			@ToString
			public static class Sessions {
				/**
				 * Placeholder value used when session fields are missing.
				 */
				private @NotNull String unknown;
				@JsonProperty("list")
				private @NotNull Listing listing;
				private @NotNull Detail status;
				private @NotNull End end;
				private @NotNull Multiple multiple;

				@Getter
				@Setter
				@ToString
				public static class Listing {
					/**
					 * Lines shown in session list output.
					 * Placeholders:
					 * - {entries}
					 */
					private @NotNull List<String> body;

					/**
					 * Entry format for a single session in list output.
					 * Placeholders:
					 * - {username}
					 * - {uniqueId}
					 * - {eligibility}
					 * - {session}
					 * - {ip}
					 */
					private @NotNull EntryFormat entry;

					/**
					 * Message shown when no sessions are available.
					 */
					private @NotNull String empty;
				}

				@Getter
				@Setter
				@ToString
				public static class Detail {
					/**
					 * Detailed session info lines.
					 * Placeholders:
					 * - {username}
					 * - {original}
					 * - {effective}
					 * - {uniqueId}
					 * - {eligibility}
					 * - {subject}
					 * - {session}
					 * - {ip}
					 * - {created} (same as {createdDateTime})
					 * - {createdDate}
					 * - {createdDateTime}
					 */
					private @NotNull List<String> body;

					/**
					 * Message shown when no active session found.
					 * Placeholders:
					 * - {target}
					 */
					private @NotNull String notFound;
				}

				@Getter
				@Setter
				@ToString
				public static class End {
					/**
					 * Message shown on successful session end.
					 * Placeholders:
					 * - {username}
					 * - {uniqueId}
					 */
					private @NotNull String ended;

					/**
					 * Message shown when no active session found.
					 * Placeholders:
					 * - {target}
					 */
					private @NotNull String notFound;

					/**
					 * Message sent to the player when their session ends.
					 */
					private @NotNull List<String> disconnect;
				}

				@Getter
				@Setter
				@ToString
				public static class Multiple {
					/**
					 * Lines shown before listing matches.
					 * Placeholders:
					 * - {target}
					 * - {count}
					 * - {entries}
					 */
					private @NotNull List<String> body;

					/**
					 * Entry formats for each match.
					 * Placeholders:
					 * - {username}
					 * - {uniqueId}
					 * - {command}
					 */
					private @NotNull EntryFormat entry;
				}
			}

		}
		/**
		 * Configuration for reload command messages.
		 */
		@Getter
		@Setter
		@ToString
		public static class Reload {
			/**
			 * Success message when reload completes successfully.
			 * Placeholders:
			 * - {prefix}: The global message prefix
			 */
			private @NotNull String success;

			/**
			 * Error message when reload fails.
			 * Placeholders:
			 * - {prefix}: The global message prefix
			 * - {error}: The error message
			 */
			private @NotNull String error;
		}


		/**
		 * Format definitions for command entry rendering.
		 */
		@Getter
		@Setter
		@ToString
		public static class EntryFormat {
			/**
			 * Format used when all required placeholders are present.
			 */
			private @NotNull String format;
			/**
			 * Format used when one or more placeholders are missing.
			 */
			private @NotNull String emptyFormat;
		}
	}

	@Getter
	@Setter
	@ToString
	public static class Providers {
		private @NotNull List<String> noProvidersAvailable;
		private @NotNull List<String> noProvidersMatched;
	}

	@Getter
	@Setter
	@ToString
	public static class Engine {
		/**
		 * Message shown when an existing session is kicked due to a new login, and to a connection that was still
		 * logging in when another connection logged in to the account.
		 */
		private @NotNull List<String> concurrentLoginKick;
		/**
		 * Message shown when a login is refused because the account is already online through another
		 * connection and the session concurrency policy is {@code REJECT_NEW}.
		 */
		private @NotNull List<String> concurrentLoginRefused;
		/**
		 * Message shown when a connection is refused because another connection, from another address, is logging
		 * in under the same username.
		 */
		private @NotNull List<String> usernameHeld;
		/**
		 * Message shown when a connection is disconnected because its login changed elsewhere while it was being
		 * written, typically because the same player continued on another proxy at the same moment. The player
		 * reconnects to continue from what was written first.
		 */
		private @NotNull List<String> concurrentChangeKick;
		private @NotNull Journey journey;
		private @NotNull Prepare prepare;

		@Getter
		@Setter
		@ToString
		public static class Prepare {
			private @NotNull List<String> handshakeDenied;
			private @NotNull Errors errors;

			@Getter
			@Setter
			@ToString
			public static class Errors {
				private @NotNull List<String> preparePolicyMissing;
			}
		}

		@Getter
		@Setter
		@ToString
		public static class Journey {
			private @NotNull Stage stage;
			private @NotNull Step step;

			@Getter
			@Setter
			@ToString
			public static class Stage {
				private @NotNull List<String> noCompletion;
			}

			@Getter
			@Setter
			@ToString
			public static class Step {
				private @NotNull List<String> noStatus;
				private @NotNull Enrollment enrollment;

				/**
				 * Enrollment prompt messages.
				 */
				@Getter
				@Setter
				@ToString
				public static class Enrollment {
					private @NotNull List<String> body;
					private @NotNull EntryFormat entryFormat;
					private @NotNull List<String> empty;
					private @NotNull Map<String, String> descriptions;

					/**
					 * Format definitions for enrollment entry rendering.
					 */
					@Getter
					@Setter
					@ToString
					public static class EntryFormat {
						/**
						 * Format used when all required placeholders are present.
						 */
						private @NotNull String format;
						/**
						 * Format used when one or more placeholders are missing.
						 */
						private @NotNull String emptyFormat;
					}
				}
			}
		}
	}

	/**
	 * Routing messages.
	 */
	@Getter
	@Setter
	@ToString
	public static class Routing {
		/**
		 * Reason shown when a server Identica routes to does not exist and the scenario of the
		 * connection has no {@code missingServer} message of its own.
		 */
		private @NotNull List<String> missingServer;
	}

	@Getter
	@Setter
	@ToString
	public static class Scenarios {
		private @NotNull Authentication authentication;
		private @NotNull Registration registration;
		private @NotNull Migration migration;

		@Getter
		@Setter
		@ToString
		public static class Authentication extends Scenario {
			private @NotNull List<String> authenticationFailed;
			private @NotNull List<String> sessionBuildFailed;
		}

		@Getter
		@Setter
		@ToString
		public static class Registration extends Scenario {
			private @NotNull List<String> registrationFailed;
			private @NotNull List<String> accountAlreadyExists;
		}

		@Getter
		@Setter
		@ToString
		public static class Migration extends Scenario {
			private @NotNull List<String> migrationFailed;
			private @NotNull List<String> cancelled;
		}

		@Getter
		@Setter
		@ToString
		public static class Scenario {
			/**
			 * Message shown when a pending pipeline expires.
			 */
			private @NotNull List<String> pipelineExpired;
			/**
			 * Message shown when the pipeline finishes without a completion result.
			 */
			private @NotNull List<String> noCompletionPipeline;
			private @NotNull ScenarioRouting routing;
			private @NotNull Errors errors;

			@Getter
			@Setter
			@ToString
			public static class Errors {
				private @NotNull List<String> preparationMissingContext;
				private @NotNull List<String> finalizeMissingResult;
				private @NotNull Identity identity;
				private @NotNull Policy policy;
				private @NotNull Session session;
				private @NotNull Journey journey;

				@Getter
				@Setter
				@ToString
				public static class Identity {
					private @NotNull List<String> groupMissingResult;
					private @NotNull List<String> profileMissing;
					private @NotNull List<String> accountMissing;
					private @NotNull Provider provider;

					@Getter
					@Setter
					@ToString
					public static class Provider {
						private @NotNull List<String> validationMissing;
						private @NotNull List<String> linkMissing;
					}
				}

				@Getter
				@Setter
				@ToString
				public static class Policy {
					private @NotNull List<String> groupMissingResult;
					private @NotNull List<String> accountReviewMissing;
					private @NotNull List<String> ensureNewAccountMissing;
					private @NotNull List<String> accountCreationMissing;
				}

				@Getter
				@Setter
				@ToString
				public static class Session {
					private @NotNull List<String> groupMissingResult;
					private @NotNull List<String> buildMissing;
				}

				@Getter
				@Setter
				@ToString
				public static class Journey {
					private @NotNull List<String> missingResult;
					private @NotNull List<String> missingContext;
					private @NotNull List<String> missingPlan;
				}
			}

			/**
			 * Routing messages of one scenario.
			 */
			@Getter
			@Setter
			@ToString
			public static class ScenarioRouting {
				/**
				 * Reason shown when a server the scenario routes to does not exist. When empty, the shared
				 * {@code routing.missingServer} is shown instead.
				 */
				private @NotNull List<String> missingServer = new ArrayList<>();
			}
		}
	}
}
