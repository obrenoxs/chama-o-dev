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

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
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
    void authenticationShouldOnlyDependOnUser() {
        noClasses().that().resideInAPackage(BASE + ".authentication..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + ".ticket..", BASE + ".progress..", BASE + ".profile..", BASE + ".github..")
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

    @Test
    void otherModulesShouldOnlyUseGitHubPublicApi() {
        noClasses().that().resideOutsideOfPackage(BASE + ".github..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + ".github.client..", BASE + ".github.config..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void githubClientShouldOnlyBeUsedByTheGitHubService() {
        classes().that().resideInAPackage(BASE + ".github.client..")
                .should().onlyBeAccessed()
                .byAnyPackage(BASE + ".github.client..", BASE + ".github.service..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void githubDtosAndExceptionsShouldNotDependOnTheRestOfTheModule() {
        noClasses().that().resideInAnyPackage(BASE + ".github.dto..", BASE + ".github.exception..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + ".github.client..", BASE + ".github.config..", BASE + ".github.service..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void githubExceptionsShouldNotDependOnDtos() {
        noClasses().that().resideInAPackage(BASE + ".github.exception..")
                .should().dependOnClassesThat().resideInAPackage(BASE + ".github.dto..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void profileShouldOnlyDependOnUserAndProgress() {
        noClasses().that().resideInAPackage(BASE + ".profile..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + ".ticket..", BASE + ".github..", BASE + ".authentication..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void progressShouldOnlyDependOnUserTicketAndGitHub() {
        noClasses().that().resideInAPackage(BASE + ".progress..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + ".profile..", BASE + ".authentication..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void noOtherModuleShouldDependOnProfile() {
        noClasses().that().resideOutsideOfPackage(BASE + ".profile..")
                .should().dependOnClassesThat().resideInAPackage(BASE + ".profile..")
                .allowEmptyShould(true)
                .check(classes);
    }
}
