plugins {
    base
}

tasks.register("socialPlatformModules") {
    group = "build"
    description = "Builds all platform modules of the social addon."

    dependsOn(
        ":social-platform-bungeecord:build",
        ":social-platform-velocity:build",
        ":social-platform-bundle:build"
    )
}
