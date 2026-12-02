package io.github.sullis.initializr;

import io.spring.initializr.generator.language.Language;

/**
 * Java versions exercised by the tests.
 */
enum JavaVersion {

    JAVA_21(Language.forId("java", "21")),
    JAVA_25(Language.forId("java", "25"));

    private final Language language;

    JavaVersion(Language language) {
        this.language = language;
    }

    Language language() {
        return language;
    }
}
