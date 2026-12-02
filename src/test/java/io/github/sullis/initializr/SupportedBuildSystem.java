package io.github.sullis.initializr;

import io.spring.initializr.generator.buildsystem.BuildSystem;
import io.spring.initializr.generator.buildsystem.gradle.GradleBuildSystem;
import io.spring.initializr.generator.buildsystem.maven.MavenBuildSystem;

/**
 * Build systems exercised by the tests.
 */
enum SupportedBuildSystem {

    MAVEN("Maven", BuildSystem.forId(MavenBuildSystem.ID)),
    GRADLE_KOTLIN("Gradle/Kotlin", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN));

    private final String label;
    private final BuildSystem buildSystem;

    SupportedBuildSystem(String label, BuildSystem buildSystem) {
        this.label = label;
        this.buildSystem = buildSystem;
    }

    String label() {
        return label;
    }

    BuildSystem buildSystem() {
        return buildSystem;
    }
}
