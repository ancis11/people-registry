package com.example.people.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the main design rule: a person type is added by adding classes only. The core (everything outside
 * the {@code types} package) must not reference any concrete type, and types must not depend on each other,
 * otherwise adding or removing a type would force changes elsewhere.
 */
class PersonTypeIsolationTest {

    private static final Path MAIN_SOURCES = Path.of("src/main/java/com/example/people");
    private static final Path TYPES = MAIN_SOURCES.resolve("types");
    private static final Pattern TYPE_REFERENCE = Pattern.compile("com\\.example\\.people\\.types\\.(\\w+)");

    @Test
    void coreDoesNotReferenceAnyConcretePersonType() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFiles(MAIN_SOURCES)) {
            if (file.startsWith(TYPES)) {
                continue;
            }
            Matcher matcher = TYPE_REFERENCE.matcher(Files.readString(file));
            while (matcher.find()) {
                violations.add(MAIN_SOURCES.relativize(file) + " -> " + matcher.group());
            }
        }

        assertThat(violations).as("core classes referencing a concrete person type").isEmpty();
    }

    @Test
    void personTypesDoNotDependOnEachOther() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFiles(TYPES)) {
            String ownType = TYPES.relativize(file).getName(0).toString();
            Matcher matcher = TYPE_REFERENCE.matcher(Files.readString(file));
            while (matcher.find()) {
                if (!matcher.group(1).equals(ownType)) {
                    violations.add(TYPES.relativize(file) + " -> " + matcher.group());
                }
            }
        }

        assertThat(violations).as("person types referencing another person type").isEmpty();
    }

    @Test
    void everyTypePackageDeclaresAStrategy() throws IOException {
        try (Stream<Path> packages = Files.list(TYPES)) {
            List<Path> typePackages = packages.filter(Files::isDirectory).toList();
            assertThat(typePackages).isNotEmpty();
            for (Path typePackage : typePackages) {
                boolean hasStrategy = javaFiles(typePackage).stream().anyMatch(file -> {
                    try {
                        return Files.readString(file).contains("extends AbstractPersonTypeStrategy")
                                || Files.readString(file).contains("implements PersonTypeStrategy");
                    } catch (IOException ex) {
                        throw new IllegalStateException(ex);
                    }
                });
                assertThat(hasStrategy).as(typePackage.getFileName() + " has a PersonTypeStrategy").isTrue();
            }
        }
    }

    private static List<Path> javaFiles(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(file -> file.toString().endsWith(".java")).toList();
        }
    }
}
