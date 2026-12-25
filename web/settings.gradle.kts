rootProject.name = "cartel-web"

// Build autonome (`./gradlew -p web …`) : le prototype web ne touche ni aux modules de l'app ni à leur CI.
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories { mavenCentral() }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
