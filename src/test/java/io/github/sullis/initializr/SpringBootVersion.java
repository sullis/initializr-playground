package io.github.sullis.initializr;

/**
 * Spring Boot versions exercised by the tests.
 *
 * @see <a href="https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now">Spring Boot 4.2.0</a>
 */
enum SpringBootVersion {

    V4_2_0("4.2.0");

    private final String version;

    SpringBootVersion(String version) {
        this.version = version;
    }

    String version() {
        return version;
    }

    @Override
    public String toString() {
        return version;
    }
}
