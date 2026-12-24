# AGENTS.md

## Identica At A Glance

Identica is a **provider-oriented Minecraft identity and authentication plugin**.
Authentication methods are modeled as **providers**, not as hard-coded product modes.

When changing behavior:

- preserve the provider-oriented design
- prefer extending an existing provider or provider contract over introducing shared-core special cases
- keep changes in the module that owns the behavior

---

## Repository Orientation

### Core Module Map

- `identica-api`
  Public API, contracts, events, shared models, and extension points. Its persistence contracts in `me.whereareiam.identica.persistence` are technology-free ports; it carries no database technology: no Dialectica, Strata or Jdbi.
- `identica-common`
  Shared runtime behavior, configuration defaults, provider coordination, routing, migration, replication integration, username conflict handling, compiled feature lifecycle coordination, and general domain logic.
- `identica-engine`
  Pipeline, step, prepare, and completion orchestration.
- `identica-adapter-*`
  Infrastructure adapters such as command handling, database persistence, and replication transport.
- `identica-adapter-database/*`
  The database family. `database-api` is published and holds the database contracts: `DatabaseService`, `DatabaseSchema`, `SchemaInstaller` and `AccountTable`. `database-schema` is published and holds the core tables (their entities and `AccountSchema`, the stream that installs and upgrades them) and `DatabaseSchemaInstaller`, which runs a schema's stream on a Jdbi, so a program outside Identica, such as a converter from another plugin, can build Identica's database. `database-common` is the implementation: the connection, repositories and persistence services, and the runtime libraries it loads through Attache; its test fixtures run schema tests on every database for the other owners. `database` is the assembly that binds them into Identica's injector. Every owner of tables (core, feature, provider, integration) declares its own `DatabaseSchema` as a Strata migration stream. Table structure is declared only with Dialectica (entities, and Dialectica schema changes in migrations), runtime reads and writes go through Dialectica's `EntityAccess` (hand-written Jdbi only for custom queries through the entity mapper), and plain standard SQL is only for one-time, rerunnable data steps inside a migration; see `docs/content/developers/extending/database-schemas`.
- `identica-platform/*`
  The platform family. `type/platform-*` are the platforms themselves: Velocity and BungeeCord/Waterfall wiring, APIs, listeners, adapters, and bootstraps. `common` holds what every platform shares: `PlatformConfiguration`, which names the adapters a platform has to provide, the event-typed adapter contracts, and the decision processors behind them. `bundle` packages the platforms into one jar.
- `identica-provider/*`
  Provider-specific behavior, including the official credential and premium providers. Credential's tables are published like the core's: `credential-schema` holds its entities and `CredentialSchema`; `credential-database` reads and writes them. `credential-api` and `premium-api` are published too, with the providers' ids and the values their rows hold. A provider's jar applies `packaging-provider-jar`, which packs only the provider's own modules and fails the build when classes of Identica's modules end up in it.
- `identica-feature/*`
  Compiled features: verification, recognition, sentinel, restriction, and restriction-join. Feature API, implementation, persistence, commands, and pipeline contributions stay in their owning feature modules; join restriction is nested under `feature-restriction/restriction-join`.
- `identica-integration/*`
  External integrations, such as usage statistics and error reports sent to bStats and FastStats through Statistica.
- `addons/*`
  Official addons: plugins of their own that ship with Identica's releases and use only its public API. Each addon is a family that groups its own modules. `addons/dialogs` shows Identica's prompts as Minecraft dialogs, with `dialogs-api`, `dialogs-common`, `dialogs-display/{display-packetevents,display-bungeecord}` (how dialogs reach the client: PacketEvents on Velocity, BungeeCord's own API on BungeeCord) and `dialogs-platform/{type/platform-velocity,type/platform-bungeecord,bundle}`; `addons/social` links accounts to chat platforms through a bot for each, with `social-common` (everything it does, and in its test fixtures a bot that speaks the protocol) and `social-platform/{type/platform-velocity,type/platform-bungeecord,bundle}` (its entry points, in one jar).
- `examples/*`
  The example addon (a separate Velocity plugin on the public API, whose checkpoints the same jar also registers on BungeeCord) and the example provider (a provider jar) that the developer documentation walks through. Not shipped; `identica-testing` runs both on a real proxy, so keep them working when the API changes.
- `identica-testing`
  Live player journeys against the packaged plugin on a real proxy, run through Anvil. Not part of the shipped plugin.
- `build-logic/`
  Shared Gradle conventions. `module-*` says what kind of module a project is: `module-java` (Java 21 toolchain, Lombok, common dependencies), `module-api` (a published `-api` module), `module-feature` (a module published in the feature group), `module-addon` (a module published in the addon group). `packaging-*` says what it produces: `packaging-publication`, `packaging-relocations`, `packaging-shaded-jar` (a loadable plugin or provider jar), `packaging-platform-jar` (a proxy's plugin jar), `packaging-bundle-jar` and `packaging-addon-jar` (an addon's plugin jar, which shades only the addon's modules and relocates nothing). A published module that is not an API applies `module-java` and `packaging-publication`.
- `docs/content/`
  User-facing and developer-facing documentation.
- `dev/`
  Local runtime scenarios, overlays, and server setup for manual validation.

### Where To Look First

- For contracts, public models, events, or extension points, start in `identica-api`.
- For shared behavior or domain rules, start in `identica-common`.
- For pipeline or orchestration behavior, start in `identica-engine`.
- For persistence, replication, or command infrastructure, start in the relevant `identica-adapter-*` module. For an owner's tables and their migrations, start with its `DatabaseSchema` and the contracts in `identica-adapter-database/database-api`.
- For proxy-specific behavior, bootstrap flow, or listeners, start in `identica-platform/type/*`. For what a platform has to provide, start in `identica-platform/common`.
- For credential-specific or premium-specific behavior, start in `identica-provider/*`.
- To limit how often something is tried, such as entering a code, use `Attempts` (`identica-api` `attempt`, implemented in `identica-common` `attempt`): it counts in the database, for every proxy. Do not add another counter.
- For username behavior (synchronization, uniqueness, conflict rules), start in `identica-api` (`identity/username`, `model/identity/username`) and `identica-common` (`identity/username`). Its phases are in `identica-engine`, and its tables are in `identica-adapter-database/database-schema`. Providers declare identity guarantees as `ProviderGuarantee`s in `identica-api`; conflict rules and outcomes go through `ConflictService` (`identica-api` `conflict`, matching in `identica-common` `conflict`).
- For optional behavior, feature-specific APIs, settings, persistence, or pipeline contributions, start in `identica-feature/*`. Core owns the `IdenticaFeature` contract and startup lifecycle; providers declare identity guarantees and supported feature integrations.
- For build behavior or packaging conventions, check `build-logic/`.
- For user-visible behavior changes, check the matching pages under `docs/content/`.

---

## Architecture Rules

### Module Boundaries

- Keep responsibilities in the narrowest owning module.
- Do not introduce cross-module shortcuts that bypass existing abstractions.
- Keep provider-specific behavior out of shared core abstractions unless that pattern already exists.
- Respect the separation between API, common, engine, adapters, platforms, providers, and integrations.

### API Surfaces

- Treat `identica-api`, every `*-api` module, and packages containing `api` as **public API surfaces**.
- Public API changes are compatibility-sensitive.
- Public API code must have complete Javadocs for public classes, interfaces, enums, and public methods.

### Existing Patterns First

- Prefer existing pipeline, provider, listener, configuration, and persistence patterns over new abstractions.
- Follow neighboring naming, packaging, and registration patterns before inventing new ones.
- If the surrounding area already has a pattern for steps, migrations, serializers, commands, or listeners, extend it instead of starting a parallel style.

---

## Runtime And Library Conventions

### Messaging And Text

- Use **Adventure** components for messaging and text handling.
- Prefer the existing Adventure-based patterns already used in shared messaging, command output, and platform adapters.
- Avoid introducing alternate text systems or ad-hoc string formatting where an Adventure component flow already exists.

### Project Libraries

Identica already relies on several `whereareiam` libraries. Reuse them when working in the areas they already own.

- `attache`
  Runtime dependency management and descriptor-driven library loading. In this repository it is the default way to bring in libraries: declare runtime-managed dependencies in Gradle, generate packaged Attache descriptors, relocate dependencies when needed, and load declared libraries at runtime on supported platforms such as Velocity.
- `dialectica`
  Used for schema and migration-related database behavior.
- `keystone`
  Shows texts to players and the console, built around Adventure: chat, titles, action bars, boss bars and sounds, chosen by admins in `display.yml`, and kinds of parts an addon adds, such as a dialog. In this repository `TextService` holds its one messenger; `MessengerFactory` of each platform builds it.
- `semantica`
  Texts and their translations. In this repository every text a player or the console reads is a method of a `@Messages` interface, whose generated implementation is bound in Guice and returns a `Message`; code hands `Message`s on and never words them. Admins change and translate texts in `languages/`.
- `commandant`
  Command convenience infrastructure built around Cloud, which it brings along (Cloud's core and annotations). In this repository it is used for definition-driven command configuration, alias/usage/permission/description overrides, help generation, pagination, and other command-facing quality-of-life behavior. Every command of Identica, its features and providers is a class written with Cloud's annotations and Commandant's `@Definition`, which `DefaultCommandService` reads with Commandant's `AnnotatedCommands`; Identica adds only `@AvailableWhilePending`. The help and the page lines are Commandant's own texts, in `languages/<language>/commandant.yml`.

Do not replace these libraries with unrelated alternatives in the same area unless explicitly asked.

### Dependencies

- Use Java 21-compatible code and APIs.
- Follow the version catalog in `gradle/libs.versions.toml` when adding or changing dependencies.
- What only `registry.whereareiam.me` has (`me.whereareiam*` and `me.lucko:jar-relocator`) stands in an `exclusiveContent` block in `settings.gradle.kts` and `build-logic/settings.gradle.kts`, so Gradle asks nobody else for it. Outside that block, Maven Central refusing a build machine stops the build before Gradle reaches the registry.
- Prefer runtime-managed dependencies through Attache.
- Do not add `implementation` dependencies unless there is no practical runtime-loading alternative.
- Add dependencies in the narrowest owning module.
- Avoid pulling platform-specific dependencies into shared modules unless that boundary already exists.
- Be aware that some platforms already ship their own library versions. This can create conflicts when Identica needs newer or different versions of the same libraries.
- Relocate dependencies when needed to avoid namespace and version conflicts with platform-provided libraries or other runtime-loaded libraries.
- When a new dependency is required, check the latest available version instead of relying on memory.

---

## Build, Test, And Validation

### Common Commands

- `./gradlew test`
- `./gradlew pluginJars`
- `./gradlew test pluginJars`
- `./gradlew integrationTest` (the tests that start database and Redis servers in containers)
- `./gradlew test assembleDistribution` (the quick part of the CI checks)

### Verification Guidance

- Prefer targeted Gradle tasks for the module you changed before running broad root verification.
- `pluginJars` is the main packaging task for proxy bootstrap jars and bundled provider jars.
- `assembleDistribution` collects the shipped files under their final names in `build/distribution/`; the root `toolkitDistribution` block declares them, and workflows upload that directory as it is.
- Add or update automated tests when behavior changes.
- Prefer extending the closest existing test suite instead of creating a parallel testing style.
- Database and replication changes may need integration-style coverage in addition to unit tests.
- `test` needs no Docker. A test that starts a container carries `@Tag("integration")` and runs only in `integrationTest`; a test on the databases of `TestDatabases` carries `@Tag("database")` (schema tests inherit it from `DatabaseSchemaContract`), so `test` runs it on H2 and SQLite and `integrationTest` on PostgreSQL, MariaDB and MySQL as well.

### Live Tests

`identica-testing` starts the packaged plugin on a real Velocity proxy with Paper backends and drives simulated players through it.

- journeys are split into suites, each a JUnit tag on the class and an `anvil<Suite>Test` task: `join` (join, entrypoint, routing, restriction), `account` (credential, verification, recognition, security), `identity` (username, identity), `operations` (administration, migration, startup, database, example), `dialogs` (the dialogs addon), `cluster` and `upgrade`; `journeySuites` in the module's build lists them
- a new journey class carries the tag of its package's suite; `@IdenticaCluster` carries `cluster` itself; `anvilTest` runs only `JourneySuitesTest`, which fails when a journey is in no suite or in several
- run them with `./gradlew :identica-testing:anvil` (every suite) or one suite, such as `./gradlew :identica-testing:anvilJoinTest --tests 'me.whereareiam.identica.testing.routing.*'`; `test` and `pluginJars` do not start them
- they need an installed Java 21 and network access on first use; a test takes about 5 seconds and several run at once, each on its own network (`-Pidentica.journeys.parallelism=1` runs them one after another)
- every test gets fresh proxies, while the `auth` and `lobby` servers start once and serve one test after another, so a journey must not depend on the state of a backend world
- add or update a journey when a change affects what a joining player experiences
- declare the network with `@Identica`, describe the player with `Journey`, and name player-facing messages through Identica's messages (`.sees(m -> m.credential()...)`) instead of copying their text
- a player who announces a hostname or connects from another loopback address joins with `Journey.of(anvil, Client.offline("Alice").through(host).from("127.0.0.2"))`; every other player connects from `127.0.0.1`
- before its first step a journey checks that Identica started on every proxy, by the lines of `StartupReport`, and otherwise fails with what the proxy printed; a journey about a failing start declares `@Identica(starts = false)`, and one that restarts a proxy calls `IdenticaStart.succeeded` afterwards
- a failed test keeps its network under `identica-testing/build/anvil/`; read the `anvil-console.log` files there, where Identica's debug logging is enabled
- run addons on the test proxies with `@Identica(addons = ...)` or `@IdenticaCluster(addons = ...)`: `Addon.EXAMPLE`, `Addon.SOCIAL`, whose journeys connect a `SocialBot`, or `Addon.DIALOGS`, which also installs PacketEvents on Velocity; `ProxyConfiguration.editGenerated(anvil, proxy, addon, ...)` changes an addon's files
- a journey answers the dialogs addon's dialogs with `seesDialog("credential/login")` and `presses("submit", fields)`, naming dialogs by the path of their file and buttons and fields by their names in it
- change a test proxy's files through `@Identica(configure = ...)` (both proxies of a cluster through `@IdenticaCluster(configure = ...)`), a `Consumer<ProxyConfiguration>` working on Identica's models; `omit` and `corrupt` cover new installations and unreadable files; `ProxyConfiguration.editGenerated` and `corruptGenerated` change the files of a running proxy before `Administrator` reloads it
- backends and clients run Minecraft 1.21.11; `@Identica(minecraft = MinecraftVersion.V1_21_1)` runs a network on 1.21.1, a client from before dialogs
- `@IdenticaCluster` starts two proxies on a shared PostgreSQL and, unless turned off, one Redis; a journey names its proxy (`Journey.offline(anvil, "Alice", PROXY_B)`) and `Administrator` runs console commands on one; these tests need Docker and are skipped without it
- journeys that start from what an earlier version of Identica left are tagged `@Tag("upgrade")` and form the `upgrade` suite; `./gradlew :identica-testing:anvilUpgradeTest` runs them, as do the manually started `Upgrade journeys` workflow and the release workflow; `ProxyConfiguration.seed(path, file)` places such a file, like the SQLite database built from the `identica-2.2.1` layouts that `EarlierInstallation` creates, before the proxy first starts
- premium accounts come from the network's own stand-in for Mojang, a `YggdrasilMock` test parameter (`yggdrasil.register(...)`), which also verifies premium logins; never add real account credentials to the repository or CI

See `docs/content/contributing/testing/`.

---

## Branching And Pull Requests

### Branch Flow

- Build each feature, fix, or isolated piece of work in its own `feature/...` branch.
- Merge feature work into `dev` through a pull request. Pull requests are merged by rebase: each commit lands on `dev` as written, so a branch holds clean conventional commits and no fixups.
- Releases are cut from `dev`: publishing the release draft tags the current `dev`.

### Pull Request Checks

- Every pull request gets the metadata check (title and label) and the checks: `test` and `assembleDistribution`, `integrationTest`, and one job per journey suite except `upgrade`, which releases run as well. Start the `Upgrade journeys` workflow on a branch that changes what an upgraded installation goes through.
- The `dev` ruleset requires every one of these checks, so no pull request merges with a failing or missing check unless an administrator bypasses it.
- Dependabot groups minor and patch updates into one pull request per ecosystem, and a major update gets a pull request of its own. Our own libraries (`me.whereareiam*`) share one pull request, major updates included. `dependabot-auto-merge.yml` turns on auto-merge for a pull request without a major update, so it merges once the checks pass; one with a major update waits for review. The merge goes through a GitHub App, because a merge by `GITHUB_TOKEN` would not start the workflows of the push to `dev`; its `MERGE_APP_CLIENT_ID` and `MERGE_APP_PRIVATE_KEY` are Dependabot secrets, since a run Dependabot starts gets no Actions secrets. When the checks gain or rename a job, update the required checks of the ruleset.
- Label a pull request with exactly one of `feature`, `change`, `bug`, `dependencies`, or with `skip-changelog`; `major` may accompany a category.
- Add `provider:credential` or `provider:premium` when a pull request or issue concerns that provider's jar; work on the plugin itself carries no such label.
- A run keeps as artifacts only what someone downloads: `identica-plugins-<version>` from a development build or release, and `test-results`, `test-results-integration` or `test-results-journeys-<suite>` when a test failed.
- Development builds are started manually and publish a development build of the next release (`4.0.0-dev.204+a92e014`: the release the draft resolves to, the commits since the last release, and the commit), resolved by devops' `release/version/resolve`: to Maven, and as a GitHub pre-release of that name with the distribution files the release attaches and the changes since the previous pre-release (the release categories of `.github/release-drafter.yml` under a development heading; the steps are devops' `release/notes/compose`, `release/prerelease/create` and `release/files/attach`, the last one shared with the release). The workflow token makes it, so it starts no release workflow and the release draft keeps counting from the last release. A published GitHub release publishes Maven artifacts, attaches the distribution, and publishes to the stores; a manual run of the release workflow only republishes to the stores.
- Entry workflows only select a trigger and call `reusable-verify.yml` and `reusable-publish.yml`; shared steps come from `whereareiam/devops`, the ones only Identica needs from `.github/actions/`, and the store publishing from `whereareiam/blockops`.
- The Gradle build cache is on. Pull requests only read caches, so `build-cache.yml` compiles on every push to `dev` and writes the Gradle cache, and runs one journey for every proxy the suites start (a Velocity proxy, on every database; the two of a cluster; a BungeeCord proxy) so `.github/actions/journey-cache` saves the servers and the libraries Identica downloads on each proxy for the journey jobs, which only read them. When the checks start running other tasks before their tests, add those tasks to its command; when a suite starts a proxy under another name, on another platform or on another database, add one of its journeys.

### Issues

- A suggestion opens with `suggestion`, the label of an idea not decided on yet. An accepted one trades it for `feature` or `change`; a declined one is closed as not planned.
- A bug report opens with `bug`.

### Release Notes

A merged pull request lands in the release draft as `* <title> ([#<number>](<url>))`, under the category of its label. The draft is written for server admins and players, so the title and the label decide what they read.

#### Titles

- use the strict format `Area: Description`, with a past-tense description of what changed for the reader: `Introduced`, `Changed`, `Fixed`, `Removed`
- describe the effect, not the implementation: `Sessions: Fixed logins through another proxy disconnecting the wrong connection`, not `Session: Tied a session to its connection`
- the draft sorts by the exact area, so spell an area exactly as listed below

Areas for admins and players:

`Authentication`, `Commands`, `Configuration`, `Credential`, `Database`, `Dialogs`, `Messages`, `Migration`, `Platform`, `Premium`, `Recognition`, `Replication`, `Restriction`, `Routing`, `Sentinel`, `Sessions`, `Social`, `Statistics`

- reuse an existing area whenever one fits; a new admin command is `Commands`, a new setting in a feature's file belongs to that feature's area
- add a new area only for something admins recognise by that name, such as a new feature, provider, or config file, and add it to this list in the same pull request
- never use module, package, or class names as an area: no `Engine`, `Pipeline`, `Capability`, `Adapter`, `Common`, `Config`

`API:` is for changes a plugin or provider developer compiles against or listens to: public types, events, provider and platform contracts. The drafter moves `API:` changes out of their category into a closing "For developers" section. A change that matters to both admins and developers takes the admin area; mention the API part in the pull request body.

#### Labels

| Label | Use for | Draft section |
| --- | --- | --- |
| `feature` | something new for admins, players, or developers | What’s new |
| `change` | changed behavior, configuration, or API | Enhancements |
| `bug` | a fix for a bug that shipped in a release | Fixes |
| `dependencies` | a library update | Dependencies |
| `skip-changelog` | anything a reader of the release would not notice | not listed |

Use `skip-changelog` for:

- internal refactors with no effect on admins, players, or the public API
- build, CI, test, and documentation-only changes
- a fix for a bug that never shipped: when the broken code was introduced after the last release, the fix belongs to the work that introduced it, not to the release notes; compare against the last release tag (`git grep <symbol> <tag>`, `git log <tag>..HEAD -- <path>`) to decide
- changes to something that was itself added after the last release and never shipped

Add `major` next to the category when admins or developers must act on upgrade: configuration moved or reset without a migration, stored data that is not carried over, or an incompatible public API change. One `major` pull request makes the draft a major version.

#### Release notes file

The drafter rebuilds the draft on every push to `dev`, so text typed into the draft is lost. Everything written by hand, such as the subtitle, the summary, upgrade notes, and security callouts, lives in `.github/release-notes.md` and is changed through pull requests like any other file.

```markdown
---
version: 3.0.0
---

# Update 3.0.0 - Shared Proxies

One or two sentences about the release.

## Upgrading

* Update from 2.2.1; older versions are not supported.
```

- the content replaces the subtitle and summary placeholders of the draft only while `version` matches the version the draft resolves to; notes of a published release therefore never reach the next draft
- when a change needs a note, add it to this file in the same pull request; if the file names an already published version, start the notes of the next release by replacing the whole file and setting `version` to the version the draft shows
- keep the heading as `# Update <version> - <subtitle>`; the stores take the subtitle as the version name
- bullets in this file are not sorted into the changelog

#### Publishing a release

- fix the changelog part of the draft by editing titles and labels of merged pull requests, then rerun the `Release drafter` workflow
- the subtitle and summary come from `.github/release-notes.md`; the release workflow stops while a placeholder is left
- the summary names what admins must do on upgrade (everything labelled `major`) and calls out security fixes
- the release workflow attaches `release-notes-bbcode.txt` for stores without automatic upload, such as spigotmc.ru

---

## Upgrade Paths

An installation is upgraded by migration streams: `identica/config`, each feature's config stream and `identica/texts`, a stream for the texts of each provider that had some, and one database stream per owner (see `docs/content/developers/extending/database-schemas`).

- 3.0.x and 4.0.x upgrade configuration directories and databases of 2.2.1 and of published 3.0.0 development builds; 4.0.x also upgrades those of 3.0.x.
- 4.0.0 also carries the texts of 2.2.1 and 3.0.x into language files: the `earlier-texts.json` table of each owner, the stream `identica/texts` and a provider's `identica/provider/<id>/texts`. They belong to these paths and go with them, together with `EarlierTexts` and `IdenticaProvider#earlierTexts()`.
- The first minor or major release after 4.0.x removes them: the steps and baselines for 2.2.1 and development-build layouts, the 2.2.1 defaults table of the provider-entry migration, and their fixtures and upgrade journeys. Strata then refuses an older installation with "upgrade through an older build first", and the notes of that release say that 4.0.x must be started once first.
- Each later release keeps upgrade paths only from the previous minor release unless a decision says otherwise; write new steps so they can be dropped the same way.

---

## Documentation Rules

### Structure

`docs/content/` is split into four sections, one per reader, each a root folder (`"root": true` in its `meta.json`) that Scriptorium shows as its own sidebar: `admins/` (Server admins), `configuration/` (Configuration reference), `developers/` and `contributing/`. Every page belongs to a section; the docs open on the first page of the first section, the overview `admins/index.md`. Put new text where its reader looks for it:

- **Getting started** (`admins/installation/`, `admins/first-configuration/`): the path from download to the first player joining.
- **Guides** (`admins/guides/<topic>/<page>/`): how something works and how to do a task, for server admins. Concepts, examples and consequences go here, never into the reference.
- **Features** (`admins/features/`): what each compiled-in feature does, how players use it, and how to turn it on, with the same order on every page: what it does, turning it on, per provider, what players see.
- **Providers** and **Addons** (`admins/providers/official/<name>/`, `admins/addons/official/<name>/`): everything about one separately shipped jar in its own subtree: `index` (overview) first, task pages in between, `settings` last. A small one may have only an overview and settings.
- **Configuration reference** (`configuration/`): one page per file of Identica and its features, at the path of that file in the data directory and titled by it (`settings.yml`, `features/sentinel/`). Each field is a `<Setting>` with `name`, `takes`, `default`, `affects` and, when it applies, `flag` (`advanced`, `warning`, `danger`, `experimental`, `reserved`), written over several lines, with at most a few sentences inside; anything longer is a guide that the field links to. A provider's own `settings` page uses `<Setting>` the same way.
- **Developers** (`developers/`): building on Identica from another plugin or a provider jar: the API, events, writing addons and providers. The developer API of an official addon goes under `developers/` too, linked from the addon's overview.
- **Contributing** (`contributing/`): working on Identica itself: building, live tests, modules and internal layout.
- **Help** (`admins/troubleshooting/`, `admins/faq/`, `admins/support/`): symptoms first, each pointing to the guide that explains the cause.

Project components for the docs go into `docs/components/<Name>.tsx`; Scriptorium renders them on the server, so they hold no state, use inline styles or Fumadocs components rather than new Tailwind classes, and never take the name of a built-in component or a Lucide icon.

Rules that keep the sections apart:

- Pages outside Developers and Contributing never name classes, methods, packages, modules, stores, adapters, caches or "the current code". Say what the admin or player notices; move the mechanism to Developers or Contributing, or drop it.
- A folder exists only for two or more pages. Nest at most two folders below a group.
- Each page is `<name>/index.mdx` (or `.md`), and each folder with several pages has a `meta.json` that orders them. Only the four section folders carry an `icon`; no other folder or page gets one. Group separators (`---Guides---`) live in the `meta.json` of their section, and a translation names them through `labels` in its own `meta.json`.

### Content

- When changing features, behavior, configuration, installation, provider flows, or other user-visible behavior, update the relevant documentation in the same work.
- Documentation in `docs/content/` should describe the **current state** of the product.
- Write normal present-state documentation for users and operators.
- Do not write historical “used to” documentation unless the task explicitly calls for migration notes or release notes.
- Prefer updating the existing relevant page over leaving behavior undocumented.
- `docs/content/` is the English source. Translations live under `docs/i18n/<language>/` with the same paths and only for translated pages.
- When you change a page or partial under `docs/content/` that has a translation, update the translation in the same work, then run `docs/i18n/check.sh stamp docs/i18n/<language>/<path>`. `docs/i18n/check.sh` lists outdated translations with the English diff; the pre-commit hook and CI run it too.
- Translate into natural language for server operators, following `docs/i18n/<language>.glossary.md`. Keep code, config keys, commands, file names and link targets unchanged.
- Put text that is the same in every language, such as configuration examples, into `_partials/` so a translation does not have to repeat it.

---

## Working Style

- Match the conventions already established in the surrounding module.
- Prefer small, scoped changes over broad cleanup unless cleanup is part of the task.
- If a change touches authentication flow, migration, replication, routing, or verification, be especially careful because regressions there can break real player access.
