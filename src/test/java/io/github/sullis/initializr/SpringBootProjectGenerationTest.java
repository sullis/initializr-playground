package io.github.sullis.initializr;

import io.spring.initializr.generator.buildsystem.BuildSystem;
import io.spring.initializr.generator.buildsystem.gradle.GradleBuildSystem;
import io.spring.initializr.generator.buildsystem.maven.MavenBuildSystem;
import io.spring.initializr.generator.language.Language;
import io.spring.initializr.generator.packaging.Packaging;
import io.spring.initializr.generator.project.MutableProjectDescription;
import io.spring.initializr.generator.test.InitializrMetadataTestBuilder;
import io.spring.initializr.generator.test.project.ProjectGeneratorTester;
import io.spring.initializr.generator.test.project.ProjectStructure;
import io.spring.initializr.generator.version.Version;
import io.spring.initializr.metadata.InitializrMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SpringBootProjectGenerationTest {

    private static final String SPRING_BOOT_3_3_VERSION = "3.3.8";
    private static final String SPRING_BOOT_3_4_VERSION = "3.4.3";
    private static final String SPRING_BOOT_3_5_VERSION = "3.5.16";
    private static final String SPRING_BOOT_4_0_VERSION = "4.0.7";
    private static final String SPRING_BOOT_4_1_VERSION = "4.1.0";
    private static final String SPRING_BOOT_4_2_VERSION = "4.2.0";
    private static final String GROUP_ID = "com.example";
    private static final String ARTIFACT_ID = "my-app";
    private static final String PACKAGE_NAME = "com.example.myapp";
    private static final Language JAVA_21 = Language.forId("java", "21");
    private static final String GRADLE_8_WRAPPER_VERSION = "gradle-8.14.5-bin.zip";
    private static final String GRADLE_9_WRAPPER_VERSION = "gradle-9.9.2-bin.zip";
    private static final String MAVEN_WRAPPER_VERSION = "apache-maven-3.10.1";

    @TempDir
    Path tempDir;

    private ProjectGeneratorTester tester;

    @BeforeEach
    void setUp() {
        this.tester = testerFor(SPRING_BOOT_4_2_VERSION, tempDir);
    }

    private ProjectGeneratorTester testerFor(String bootVersion, Path dir) {
        InitializrMetadata metadata = InitializrMetadataTestBuilder.withBasicDefaults()
                .addBootVersion(bootVersion, true)
                .build();
        return new ProjectGeneratorTester()
                .withDirectory(dir)
                .withIndentingWriterFactory()
                .withBean(InitializrMetadata.class, () -> metadata);
    }

    private MutableProjectDescription buildDescription(BuildSystem buildSystem) {
        return buildDescription(buildSystem, SPRING_BOOT_4_2_VERSION);
    }

    private MutableProjectDescription buildDescription(BuildSystem buildSystem, String bootVersion) {
        MutableProjectDescription description = new MutableProjectDescription();
        description.setPlatformVersion(Version.parse(bootVersion));
        description.setBuildSystem(buildSystem);
        description.setLanguage(JAVA_21);
        description.setPackaging(Packaging.forId("jar"));
        description.setGroupId(GROUP_ID);
        description.setArtifactId(ARTIFACT_ID);
        description.setName("my-app");
        description.setDescription("Demo Spring Boot project");
        description.setApplicationName("MyAppApplication");
        description.setPackageName(PACKAGE_NAME);
        return description;
    }

    private MutableProjectDescription mavenJavaDescription() {
        return buildDescription(BuildSystem.forId(MavenBuildSystem.ID));
    }

    private MutableProjectDescription gradleGroovyJavaDescription() {
        return buildDescription(BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_GROOVY));
    }

    private MutableProjectDescription gradleKotlinJavaDescription() {
        return buildDescription(BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN));
    }

    @Test
    void generatesMavenBuildFile() {
        ProjectStructure project = tester.generate(mavenJavaDescription());
        assertThat(project).hasMavenBuild();
    }

    @Test
    void generatesSpringBootParentInPom() {
        ProjectStructure project = tester.generate(mavenJavaDescription());
        assertThat(project).mavenBuild()
                .hasParent("org.springframework.boot", "spring-boot-starter-parent", SPRING_BOOT_4_2_VERSION);
    }

    @Test
    void generatesCorrectGroupAndArtifact() {
        ProjectStructure project = tester.generate(mavenJavaDescription());
        assertThat(project).mavenBuild()
                .hasGroupId(GROUP_ID)
                .hasArtifactId(ARTIFACT_ID);
    }

    @Test
    void generatesMavenWrapper() {
        ProjectStructure project = tester.generate(mavenJavaDescription());
        assertThat(project).hasMavenWrapper();
        assertThat(project).textFile(".mvn/wrapper/maven-wrapper.properties")
                .contains(MAVEN_WRAPPER_VERSION);
    }

    static Stream<Arguments> buildSystems() {
        return Stream.of(
                Arguments.arguments("Maven", BuildSystem.forId(MavenBuildSystem.ID)),
                Arguments.arguments("Gradle/Groovy", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_GROOVY)),
                Arguments.arguments("Gradle/Kotlin", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("buildSystems")
    void generatesMainApplicationClass(String label, BuildSystem buildSystem, @TempDir Path dir) {
        ProjectStructure project = testerFor(SPRING_BOOT_4_2_VERSION, dir).generate(buildDescription(buildSystem));
        assertThat(project).asJvmModule(JAVA_21)
                .hasMainSource(PACKAGE_NAME, "MyAppApplication");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("buildSystems")
    void generatesTestClass(String label, BuildSystem buildSystem, @TempDir Path dir) {
        ProjectStructure project = testerFor(SPRING_BOOT_4_2_VERSION, dir).generate(buildDescription(buildSystem));
        assertThat(project).asJvmModule(JAVA_21)
                .hasTestSource(PACKAGE_NAME, "MyAppApplicationTests");
    }

    @Test
    void generatesMavenGitIgnore() {
        assertThat(tester.generate(mavenJavaDescription())).textFile(".gitignore")
                .contains("target/");
    }

    @Test
    void generatesGradleGitIgnore() {
        assertThat(tester.generate(gradleGroovyJavaDescription())).textFile(".gitignore")
                .contains(".gradle");
    }

    @ParameterizedTest(name = "Spring Boot {0}")
    @ValueSource(strings = {
            SPRING_BOOT_3_3_VERSION,
            SPRING_BOOT_3_4_VERSION,
            SPRING_BOOT_3_5_VERSION,
            SPRING_BOOT_4_0_VERSION,
            SPRING_BOOT_4_1_VERSION,
            SPRING_BOOT_4_2_VERSION
    })
    void generatesMavenProjectForMultipleSpringBootVersions(String bootVersion, @TempDir Path versionTempDir) {
        ProjectGeneratorTester versionedTester = testerFor(bootVersion, versionTempDir);

        ProjectStructure project = versionedTester.generate(buildDescription(BuildSystem.forId(MavenBuildSystem.ID), bootVersion));
        assertThat(project).hasMavenBuild();
        assertThat(project).mavenBuild()
                .hasParent("org.springframework.boot", "spring-boot-starter-parent", bootVersion);
    }

    @Test
    void generatesGroovyDslGradleBuildFile() {
        ProjectStructure project = tester.generate(gradleGroovyJavaDescription());
        assertThat(project).hasGroovyDslGradleBuild();
    }

    static Stream<Arguments> gradleBuildSystemsAndBootVersions() {
        return Stream.of(
                Arguments.arguments("Gradle/Groovy", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_GROOVY), SPRING_BOOT_3_5_VERSION, GRADLE_8_WRAPPER_VERSION),
                Arguments.arguments("Gradle/Kotlin", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN), SPRING_BOOT_3_5_VERSION, GRADLE_8_WRAPPER_VERSION),
                Arguments.arguments("Gradle/Groovy", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_GROOVY), SPRING_BOOT_4_2_VERSION, GRADLE_9_WRAPPER_VERSION),
                Arguments.arguments("Gradle/Kotlin", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN), SPRING_BOOT_4_2_VERSION, GRADLE_9_WRAPPER_VERSION)
        );
    }

    @ParameterizedTest(name = "{0} / Spring Boot {2}")
    @MethodSource("gradleBuildSystemsAndBootVersions")
    void generatesGradleWrapper(String label, BuildSystem buildSystem, String bootVersion, String expectedWrapperVersion, @TempDir Path dir) {
        ProjectStructure project = testerFor(bootVersion, dir).generate(buildDescription(buildSystem, bootVersion));
        assertThat(project).hasGradleWrapper();
        assertThat(project).textFile("gradle/wrapper/gradle-wrapper.properties")
                .contains(expectedWrapperVersion);
    }

    @Test
    void generatesKotlinDslGradleBuildFile() {
        ProjectStructure project = tester.generate(gradleKotlinJavaDescription());
        assertThat(project).hasKotlinDslGradleBuild();
    }

}

