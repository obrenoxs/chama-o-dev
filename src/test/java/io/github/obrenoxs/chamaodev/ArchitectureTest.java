package io.github.obrenoxs.chamaodev;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {

    private static final String BASE = "io.github.obrenoxs.chamaodev";
    private static final List<String> MODULES =
            List.of("user", "ticket", "progress", "profile", "authentication", "github");

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(BASE);
    }

    @Test
    void modulesShouldBeFreeOfCycles() {
        slices().matching(BASE + ".(*)..")
                .should().beFreeOfCycles()
                .allowEmptyShould(true)
                .check(classes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "ticket", "github"})
    void independentModulesShouldNotDependOnOtherModules(String module) {
        String[] otherModules = MODULES.stream()
                .filter(other -> !other.equals(module))
                .map(other -> BASE + "." + other + "..")
                .toArray(String[]::new);

        noClasses().that().resideInAPackage(BASE + "." + module + "..")
                .should().dependOnClassesThat().resideInAnyPackage(otherModules)
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void controllersShouldNotAccessRepositories() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..repository..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void controllersShouldNotDependOnEntities() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().areAnnotatedWith(Entity.class)
                .allowEmptyShould(true)
                .check(classes);
    }
}