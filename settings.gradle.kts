pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "baios-smart-toolbox"
include(":apps:android", ":modules:tool-api", ":tools:example-converter")
include(":tools:everyday-suite")

include(":tools:media-suite", ":tools:productivity-suite")

include(":modules:toolbox-ui")
