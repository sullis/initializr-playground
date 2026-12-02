package io.github.sullis.initializr;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs a build tool wrapper script (such as {@code gradlew} or {@code mvnw}) in a generated project.
 */
class WrapperInvoker {

    /**
     * Outcome of a wrapper invocation.
     */
    record Result(int exitCode, String output) {

        boolean isSuccess() {
            return exitCode == 0;
        }
    }

    static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(5);

    private final Path projectDirectory;
    private final String wrapperName;
    private final List<String> defaultArgs;
    private final Duration timeout;

    WrapperInvoker(Path projectDirectory, String wrapperName, List<String> defaultArgs, Duration timeout) {
        this.projectDirectory = projectDirectory;
        this.wrapperName = wrapperName;
        this.defaultArgs = List.copyOf(defaultArgs);
        this.timeout = timeout;
    }

    /**
     * Run {@code ./<wrapper> <default args> <args>} in the project directory.
     */
    Result run(String... args) {
        Path wrapper = projectDirectory.resolve(wrapperName);
        if (!Files.isRegularFile(wrapper)) {
            throw new IllegalStateException("No " + wrapperName + " found in " + projectDirectory);
        }
        if (!wrapper.toFile().setExecutable(true)) {
            throw new IllegalStateException("Could not make " + wrapperName + " executable: " + wrapper);
        }
        List<String> command = new ArrayList<>();
        command.add(wrapper.toAbsolutePath().toString());
        command.addAll(defaultArgs);
        command.addAll(List.of(args));

        Path outputFile = null;
        try {
            outputFile = Files.createTempFile("wrapper-invoker", ".log");
            Process process = new ProcessBuilder(command)
                    .directory(projectDirectory.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(outputFile.toFile())
                    .start();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Timed out after " + timeout + ": " + command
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
