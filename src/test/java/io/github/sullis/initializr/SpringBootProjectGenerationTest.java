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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SpringBootProjectGenerationTest {

    private static final String GROUP_ID = "com.example";
    private static final String ARTIFACT_ID = "my-app";
    private static final String PACKAGE_NAME = "com.example.myapp";
    private static final Language JAVA_DEFAULT = JavaVersion.JAVA_21.language();
    private static final String GRADLE_9_WRAPPER_VERSION = "gradle-9.9.2-bin.zip";
    private static final String MAVEN_WRAPPER_VERSION = "apache-maven-3.10.1";

    @TempDir
    Path tempDir;

    private ProjectGeneratorTester tester;

    @BeforeEach
    void setUp() {
        this.tester = testerFor(SpringBootVersion.V4_2_0.version(), tempDir);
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
        return buildDescription(buildSystem, SpringBootVersion.V4_2_0.version());
    }

    private MutableProjectDescription buildDescription(BuildSystem buildSystem, String bootVersion) {
        MutableProjectDescription description = new MutableProjectDescription();
        description.setPlatformVersion(Version.parse(bootVersion));
        description.setBuildSystem(buildSystem);
        description.setLanguage(JAVA_DEFAULT);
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
                .hasParent("org.springframework.boot", "spring-boot-starter-parent", SpringBootVersion.V4_2_0.version());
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
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir).generate(buildDescription(buildSystem));
        assertThat(project).asJvmModule(JAVA_DEFAULT)
                .hasMainSource(PACKAGE_NAME, "MyAppApplication");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("buildSystems")
    void generatesTestClass(String label, BuildSystem buildSystem, @TempDir Path dir) {
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir).generate(buildDescription(buildSystem));
        assertThat(project).asJvmModule(JAVA_DEFAULT)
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
    @EnumSource(SpringBootVersion.class)
    void generatesMavenProjectForMultipleSpringBootVersions(SpringBootVersion springBootVersion, @TempDir Path versionTempDir) {
        String bootVersion = springBootVersion.version();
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
                Arguments.arguments("Gradle/Groovy", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_GROOVY), SpringBootVersion.V4_2_0.version(), GRADLE_9_WRAPPER_VERSION),
                Arguments.arguments("Gradle/Kotlin", BuildSystem.forIdAndDialect(GradleBuildSystem.ID, GradleBuildSystem.DIALECT_KOTLIN), SpringBootVersion.V4_2_0.version(), GRADLE_9_WRAPPER_VERSION)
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

