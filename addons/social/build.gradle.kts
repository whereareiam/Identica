plugins {
    base
}

tasks.register("socialModules") {
    group = "build"
    description = "Builds all modules of the social addon."

    dependsOn(
        ":social-common:build",
        ":social-platform:socialPlatformModules"
    )
}
