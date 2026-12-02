package io.github.sullis.initializr;

import io.spring.initializr.generator.test.project.ProjectStructure;

import java.time.Duration;
import java.util.List;

/**
 * Runs the Maven wrapper of a generated project.
 */
final class MavenInvoker extends WrapperInvoker {

    MavenInvoker(ProjectStructure project) {
        this(project, DEFAULT_TIMEOUT);
    }

    MavenInvoker(ProjectStructure project, Duration timeout) {
        super(project.getProjectDirectory(), "mvnw", List.of("-B", "-ntp"), timeout);
    }
}
