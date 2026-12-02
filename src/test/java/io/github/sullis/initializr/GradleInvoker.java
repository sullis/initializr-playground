package io.github.sullis.initializr;

import io.spring.initializr.generator.test.project.ProjectStructure;

import java.time.Duration;
import java.util.List;

/**
 * Runs the Gradle wrapper of a generated project.
 */
final class GradleInvoker extends WrapperInvoker {

    GradleInvoker(ProjectStructure project) {
        this(project, DEFAULT_TIMEOUT);
    }

    GradleInvoker(ProjectStructure project, Duration timeout) {
        super(project.getProjectDirectory(), "gradlew", List.of("--no-daemon", "--console=plain"), timeout);
    }
}
