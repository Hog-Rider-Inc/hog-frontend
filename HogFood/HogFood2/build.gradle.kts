// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    id("org.sonarqube") version "7.5.0.8588"

}

sonar {
    properties {
        property("sonar.projectKey", "Hog-Rider-Inc_hog-frontend")
        property("sonar.organization", "hog-rider-inc")
        property("sonar.host.url", "https://sonarcloud.io")
    }
}