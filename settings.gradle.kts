rootProject.name = "Identica"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")

    // Gradle asks the repositories in order and gives up when one of them fails, as Maven Central does for GitHub's
    // machines with "429 Too Many Requests". So nobody else is asked for what only our registry has.
    repositories {
        exclusiveContent {
            forRepositories(mavenLocal(), maven("https://registry.whereareiam.me/maven/packages"))
            filter { includeGroupAndSubgroups("me.whereareiam") }
        }

        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)

    repositories {
        exclusiveContent {
            forRepositories(mavenLocal(), maven("https://registry.whereareiam.me/maven/packages"))
            filter {
                includeGroupAndSubgroups("me.whereareiam")
                includeModule("me.lucko", "jar-relocator")
            }
        }

        mavenLocal()
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://oss.sonatype.org/content/repositories/snapshots/")
        maven("https://repo.faststats.dev/releases")
        maven("https://repo.opencollab.dev/main/")
        maven("https://repo.opencollab.dev/maven-snapshots/")
        maven("https://repo.codemc.io/repository/maven-releases/") {
            content { includeGroup("com.github.retrooper") }
        }
        // PacketEvents publishes its Velocity plugin jar only as a GitHub release asset; the journeys install it.
        ivy("https://github.com/") {
            patternLayout { artifact("[organisation]/[module]/releases/download/v[revision]/[artifact]-[revision].[ext]") }
            metadataSources { artifact() }
            content { includeModule("retrooper", "packetevents") }
        }
    }
}

include(":identica-api")
project(":identica-api").projectDir = file("identica-api")

include(":identica-testing")
project(":identica-testing").projectDir = file("identica-testing")

include(":identica-common")
project(":identica-common").projectDir = file("identica-common")

include(":identica-engine")
project(":identica-engine").projectDir = file("identica-engine")

include(":identica-adapter-command")
project(":identica-adapter-command").projectDir = file("identica-adapter-command")

include(":identica-adapter-database")
project(":identica-adapter-database").projectDir = file("identica-adapter-database/database")

include(":identica-adapter-database-api")
project(":identica-adapter-database-api").projectDir = file("identica-adapter-database/database-api")

include(":identica-adapter-database-schema")
project(":identica-adapter-database-schema").projectDir = file("identica-adapter-database/database-schema")

include(":identica-adapter-database-common")
project(":identica-adapter-database-common").projectDir = file("identica-adapter-database/database-common")

include(":identica-adapter-replication")
project(":identica-adapter-replication").projectDir = file("identica-adapter-replication")

include(":examples")
project(":examples").projectDir = file("examples")

include(":example-addon")
project(":example-addon").projectDir = file("examples/addon")

include(":example-provider")
project(":example-provider").projectDir = file("examples/provider")

include(":identica-integration")
project(":identica-integration").projectDir = file("identica-integration")

include(":integration-statistics")
project(":integration-statistics").projectDir = file("identica-integration/integration-statistics")

include(":identica-platform")
project(":identica-platform").projectDir = file("identica-platform")

include(":identica-platform:bundle")
project(":identica-platform:bundle").projectDir = file("identica-platform/bundle")

include(":identica-platform:common")
project(":identica-platform:common").projectDir = file("identica-platform/common")

include(":platform-velocity")
project(":platform-velocity").projectDir = file("identica-platform/type/platform-velocity")

include(":platform-bungeecord")
project(":platform-bungeecord").projectDir = file("identica-platform/type/platform-bungeecord")

include(":platform-velocity-api")
project(":platform-velocity-api").projectDir = file("identica-platform/type/platform-velocity/api")

include(":platform-bungeecord-api")
project(":platform-bungeecord-api").projectDir = file("identica-platform/type/platform-bungeecord/api")

include(":platform-velocity-bootstrap")
project(":platform-velocity-bootstrap").projectDir = file("identica-platform/type/platform-velocity/bootstrap")

include(":platform-bungeecord-bootstrap")
project(":platform-bungeecord-bootstrap").projectDir = file("identica-platform/type/platform-bungeecord/bootstrap")

include(":identica-provider")
project(":identica-provider").projectDir = file("identica-provider")

include(":identica-feature")
project(":identica-feature").projectDir = file("identica-feature")

include(":feature-verification")
project(":feature-verification").projectDir = file("identica-feature/feature-verification/verification")

include(":feature-verification-api")
project(":feature-verification-api").projectDir = file("identica-feature/feature-verification/verification-api")

include(":feature-verification-common")
project(":feature-verification-common").projectDir = file("identica-feature/feature-verification/verification-common")

include(":feature-verification-database")
project(":feature-verification-database").projectDir = file("identica-feature/feature-verification/verification-database")

include(":feature-sentinel")
project(":feature-sentinel").projectDir = file("identica-feature/feature-sentinel/sentinel")

include(":feature-sentinel-api")
project(":feature-sentinel-api").projectDir = file("identica-feature/feature-sentinel/sentinel-api")

include(":feature-sentinel-common")
project(":feature-sentinel-common").projectDir = file("identica-feature/feature-sentinel/sentinel-common")

include(":feature-recognition")
project(":feature-recognition").projectDir = file("identica-feature/feature-recognition/recognition")

include(":feature-recognition-api")
project(":feature-recognition-api").projectDir = file("identica-feature/feature-recognition/recognition-api")

include(":feature-recognition-common")
project(":feature-recognition-common").projectDir = file("identica-feature/feature-recognition/recognition-common")

include(":feature-restriction")
project(":feature-restriction").projectDir = file("identica-feature/feature-restriction/restriction")

include(":feature-restriction-api")
project(":feature-restriction-api").projectDir = file("identica-feature/feature-restriction/restriction-api")

include(":feature-restriction-common")
project(":feature-restriction-common").projectDir = file("identica-feature/feature-restriction/restriction-common")

include(":feature-restriction-join")
project(":feature-restriction-join").projectDir = file("identica-feature/feature-restriction/restriction-join/join")

include(":feature-restriction-join-api")
project(":feature-restriction-join-api").projectDir =
    file("identica-feature/feature-restriction/restriction-join/join-api")

include(":feature-restriction-join-common")
project(":feature-restriction-join-common").projectDir =
    file("identica-feature/feature-restriction/restriction-join/join-common")

include(":provider-credential")
project(":provider-credential").projectDir = file("identica-provider/provider-credential")

include(":provider-credential-runtime")
project(":provider-credential-runtime").projectDir = file("identica-provider/provider-credential/credential")

include(":provider-credential-common")
project(":provider-credential-common").projectDir = file("identica-provider/provider-credential/credential-common")

include(":provider-credential-api")
project(":provider-credential-api").projectDir = file("identica-provider/provider-credential/credential-api")

include(":provider-credential-cryptography")
project(":provider-credential-cryptography").projectDir = file("identica-provider/provider-credential/credential-cryptography")

include(":provider-credential-cryptography-common")
project(":provider-credential-cryptography-common").projectDir =
    file("identica-provider/provider-credential/credential-cryptography/common")

include(":provider-credential-cryptography-argon2")
project(":provider-credential-cryptography-argon2").projectDir =
    file("identica-provider/provider-credential/credential-cryptography/cryptography-argon2")

include(":provider-credential-cryptography-bcrypt")
project(":provider-credential-cryptography-bcrypt").projectDir =
    file("identica-provider/provider-credential/credential-cryptography/cryptography-bcrypt")

include(":provider-credential-cryptography-sha")
project(":provider-credential-cryptography-sha").projectDir =
    file("identica-provider/provider-credential/credential-cryptography/cryptography-sha")

include(":provider-credential-schema")
project(":provider-credential-schema").projectDir = file("identica-provider/provider-credential/credential-schema")

include(":provider-credential-database")
project(":provider-credential-database").projectDir = file("identica-provider/provider-credential/credential-database")

include(":provider-premium")
project(":provider-premium").projectDir = file("identica-provider/provider-premium")

include(":provider-premium-runtime")
project(":provider-premium-runtime").projectDir = file("identica-provider/provider-premium/premium")

include(":provider-premium-api")
project(":provider-premium-api").projectDir = file("identica-provider/provider-premium/premium-api")

include(":provider-premium-platform")
project(":provider-premium-platform").projectDir = file("identica-provider/provider-premium/premium-platform")

include(":provider-premium-platform-velocity")
project(":provider-premium-platform-velocity").projectDir =
    file("identica-provider/provider-premium/premium-platform/platform-velocity")

include(":provider-premium-platform-bungeecord")
project(":provider-premium-platform-bungeecord").projectDir =
    file("identica-provider/provider-premium/premium-platform/platform-bungeecord")

include(":addons")
project(":addons").projectDir = file("addons")

include(":addon-dialogs")
project(":addon-dialogs").projectDir = file("addons/dialogs")

include(":dialogs-api")
project(":dialogs-api").projectDir = file("addons/dialogs/dialogs-api")

include(":dialogs-common")
project(":dialogs-common").projectDir = file("addons/dialogs/dialogs-common")

include(":dialogs-display")
project(":dialogs-display").projectDir = file("addons/dialogs/dialogs-display")

include(":dialogs-display-packetevents")
project(":dialogs-display-packetevents").projectDir = file("addons/dialogs/dialogs-display/display-packetevents")

include(":dialogs-display-bungeecord")
project(":dialogs-display-bungeecord").projectDir = file("addons/dialogs/dialogs-display/display-bungeecord")

include(":dialogs-platform")
project(":dialogs-platform").projectDir = file("addons/dialogs/dialogs-platform")

include(":dialogs-platform-velocity")
project(":dialogs-platform-velocity").projectDir = file("addons/dialogs/dialogs-platform/type/platform-velocity")

include(":dialogs-platform-bungeecord")
project(":dialogs-platform-bungeecord").projectDir = file("addons/dialogs/dialogs-platform/type/platform-bungeecord")

include(":dialogs-platform-bundle")
project(":dialogs-platform-bundle").projectDir = file("addons/dialogs/dialogs-platform/bundle")

include(":addon-social")
project(":addon-social").projectDir = file("addons/social")

include(":social-common")
project(":social-common").projectDir = file("addons/social/social-common")

include(":social-platform")
project(":social-platform").projectDir = file("addons/social/social-platform")

include(":social-platform-velocity")
project(":social-platform-velocity").projectDir = file("addons/social/social-platform/type/platform-velocity")

include(":social-platform-bungeecord")
project(":social-platform-bungeecord").projectDir = file("addons/social/social-platform/type/platform-bungeecord")

include(":social-platform-bundle")
project(":social-platform-bundle").projectDir = file("addons/social/social-platform/bundle")
