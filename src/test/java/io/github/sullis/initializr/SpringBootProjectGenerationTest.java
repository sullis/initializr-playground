package io.github.sullis.initializr;

import io.spring.initializr.generator.buildsystem.BuildSystem;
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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SpringBootProjectGenerationTest {

    private static final String GROUP_ID = "com.example";
    private static final String ARTIFACT_ID = "my-app";
    private static final String PACKAGE_NAME = "com.example.myapp";
    private static final Language JAVA_DEFAULT = JavaVersion.JAVA_21.language();
    private static final String GRADLE_9_WRAPPER_VERSION_PREFIX = "gradle-9";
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
        return buildDescription(buildSystem, bootVersion, JAVA_DEFAULT);
    }

    private MutableProjectDescription buildDescription(BuildSystem buildSystem, String bootVersion, Language language) {
        MutableProjectDescription description = new MutableProjectDescription();
        description.setPlatformVersion(Version.parse(bootVersion));
        description.setBuildSystem(buildSystem);
        description.setLanguage(language);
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
        return buildDescription(SupportedBuildSystem.MAVEN.buildSystem());
    }

    private MutableProjectDescription gradleKotlinJavaDescription() {
        return buildDescription(SupportedBuildSystem.GRADLE_KOTLIN.buildSystem());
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

    static Stream<Arguments> buildSystemsAndJavaVersions() {
        return Stream.of(SupportedBuildSystem.values())
                .flatMap(b -> Stream.of(JavaVersion.values())
                        .map(j -> Arguments.arguments(b.label(), b.buildSystem(), j)));
    }

    @ParameterizedTest(name = "{0} / {2}")
    @MethodSource("buildSystemsAndJavaVersions")
    void generatesMainApplicationClass(String label, BuildSystem buildSystem, JavaVersion javaVersion, @TempDir Path dir) {
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir)
                .generate(buildDescription(buildSystem, SpringBootVersion.V4_2_0.version(), javaVersion.language()));
        assertThat(project).asJvmModule(javaVersion.language())
                .hasMainSource(PACKAGE_NAME, "MyAppApplication");
    }

    @ParameterizedTest(name = "{0} / {2}")
    @MethodSource("buildSystemsAndJavaVersions")
    void generatesTestClass(String label, BuildSystem buildSystem, JavaVersion javaVersion, @TempDir Path dir) {
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir)
                .generate(buildDescription(buildSystem, SpringBootVersion.V4_2_0.version(), javaVersion.language()));
        assertThat(project).asJvmModule(javaVersion.language())
                .hasTestSource(PACKAGE_NAME, "MyAppApplicationTests");
    }

    @Test
    void generatesMavenGitIgnore() {
        assertThat(tester.generate(mavenJavaDescription())).textFile(".gitignore")
                .contains("target/");
    }

    @Test
    void generatesGradleGitIgnore() {
        assertThat(tester.generate(gradleKotlinJavaDescription())).textFile(".gitignore")
                .contains(".gradle");
    }

    static Stream<Arguments> springBootAndJavaVersions() {
        return Stream.of(SpringBootVersion.values())
                .flatMap(b -> Stream.of(JavaVersion.values())
                        .map(j -> Arguments.arguments(b, j)));
    }

    @ParameterizedTest(name = "Spring Boot {0} / {1}")
    @MethodSource("springBootAndJavaVersions")
    void generatesMavenProjectForMultipleSpringBootVersions(SpringBootVersion springBootVersion, JavaVersion javaVersion, @TempDir Path versionTempDir) {
        String bootVersion = springBootVersion.version();
        ProjectGeneratorTester versionedTester = testerFor(bootVersion, versionTempDir);

        ProjectStructure project = versionedTester.generate(
                buildDescription(SupportedBuildSystem.MAVEN.buildSystem(), bootVersion, javaVersion.language()));
        assertThat(project).hasMavenBuild();
        assertThat(project).mavenBuild()
                .hasParent("org.springframework.boot", "spring-boot-starter-parent", bootVersion);
        assertThat(project).textFile("pom.xml")
                .contains("<java.version>" + javaVersion.language().jvmVersion() + "</java.version>");
    }

    static Stream<Arguments> gradleBuildSystemsAndBootVersions() {
        return Stream.of(
                Arguments.arguments(SupportedBuildSystem.GRADLE_KOTLIN.label(), SupportedBuildSystem.GRADLE_KOTLIN.buildSystem(), SpringBootVersion.V4_2_0.version(), GRADLE_9_WRAPPER_VERSION_PREFIX)
        );
    }

    @ParameterizedTest(name = "{0} / Spring Boot {2}")
    @MethodSource("gradleBuildSystemsAndBootVersions")
    void generatesGradleWrapper(String label, BuildSystem buildSystem, String bootVersion, String expectedWrapperVersionPrefix, @TempDir Path dir) {
        ProjectStructure project = testerFor(bootVersion, dir).generate(buildDescription(buildSystem, bootVersion));
        assertThat(project).hasGradleWrapper();
        assertThat(project).textFile("gradle/wrapper/gradle-wrapper.properties")
                .contains(expectedWrapperVersionPrefix);
    }

    private static void assumeJdkAtLeast(JavaVersion javaVersion) {
        int requiredJdk = Integer.parseInt(javaVersion.language().jvmVersion());
        assumeTrue(Runtime.version().feature() >= requiredJdk,
                "Requires JDK " + requiredJdk + " or newer, running " + Runtime.version().feature());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(JavaVersion.class)
    void generatedGradleProjectBuilds(JavaVersion javaVersion, @TempDir Path dir) {
        assumeJdkAtLeast(javaVersion);
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir)
                .generate(buildDescription(SupportedBuildSystem.GRADLE_KOTLIN.buildSystem(),
                        SpringBootVersion.V4_2_0.version(), javaVersion.language()));

        WrapperInvoker.Result result = new GradleInvoker(project).run("build");

        assertThat(result.isSuccess()).as(result.output()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(JavaVersion.class)
    void generatedMavenProjectBuilds(JavaVersion javaVersion, @TempDir Path dir) {
        assumeJdkAtLeast(javaVersion);
        ProjectStructure project = testerFor(SpringBootVersion.V4_2_0.version(), dir)
                .generate(buildDescription(SupportedBuildSystem.MAVEN.buildSystem(),
                        SpringBootVersion.V4_2_0.version(), javaVersion.language()));

        WrapperInvoker.Result result = new MavenInvoker(project).run("verify");

        assertThat(result.isSuccess()).as(result.output()).isTrue();
    }

    @Test
    void generatesKotlinDslGradleBuildFile() {
        ProjectStructure project = tester.generate(gradleKotlinJavaDescription());
        assertThat(project).hasKotlinDslGradleBuild();
    }

}

