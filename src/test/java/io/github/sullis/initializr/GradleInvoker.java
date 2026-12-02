package io.github.sullis.initializr;

import io.spring.initializr.generator.test.project.ProjectStructure;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs the Gradle wrapper of a generated project.
 */
final class GradleInvoker {

    /**
     * Outcome of a Gradle invocation.
     */
    record Result(int exitCode, String output) {

        boolean isSuccess() {
            return exitCode == 0;
        }
    }

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(5);

    private final Path projectDirectory;
    private final Duration timeout;

    GradleInvoker(ProjectStructure project) {
        this(project.getProjectDirectory(), DEFAULT_TIMEOUT);
    }

    GradleInvoker(Path projectDirectory, Duration timeout) {
        this.projectDirectory = projectDirectory;
        this.timeout = timeout;
    }

    /**
     * Run {@code ./gradlew <args>} in the project directory.
     */
    Result run(String... args) {
        Path wrapper = projectDirectory.resolve("gradlew");
        if (!Files.isRegularFile(wrapper)) {
            throw new IllegalStateException("No gradlew found in " + projectDirectory);
        }
        if (!wrapper.toFile().setExecutable(true)) {
            throw new IllegalStateException("Could not make gradlew executable: " + wrapper);
        }
        List<String> command = new ArrayList<>();
        command.add(wrapper.toAbsolutePath().toString());
        command.add("--no-daemon");
        command.add("--console=plain");
        command.addAll(List.of(args));

        Path outputFile = null;
        try {
            outputFile = Files.createTempFile("gradle-invoker", ".log");
            Process process = new ProcessBuilder(command)
                    .directory(projectDirectory.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(outputFile.toFile())
                    .start();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Gradle timed out after " + timeout + ": " + command
                        + "\n" + Files.readString(outputFile, StandardCharsets.UTF_8));
            }
            return new Result(process.exitValue(), Files.readString(outputFile, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to run " + command, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while running " + command, e);
        } finally {
            if (outputFile != null) {
                try {
                    Files.deleteIfExists(outputFile);
                } catch (IOException ignored) {
                    // best effort
                }
            }
        }
    }
}
