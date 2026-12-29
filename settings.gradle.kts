pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }
}

rootProject.name = "mc-server"

include("core-api", "core", "hub", "minigry", "lowy", "smecz", "legendy", "las", "lowisko", "znajomi", "kosmetyki", "rangi", "tab", "uwagi", "link-protocol", "link")
