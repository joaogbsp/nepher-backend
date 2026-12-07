package br.com.nepher.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/** Regras de código complementares às fronteiras do Spring Modulith (PM §45, §51). */
class ArchitectureRulesTest {

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("br.com.nepher");

    @Test
    void noFieldInjection() {
        noFields().should().beAnnotatedWith(Autowired.class)
                .because("injeção deve ser por construtor (PM §51)")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void controllersDoNotUseRepositoriesDirectly() {
        noClasses().that().areAnnotatedWith(RestController.class)
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .because("controllers delegam a serviços de aplicação; regras não ficam no controller")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void sharedDoesNotDependOnDomainModules() {
        noClasses().that().resideInAPackage("br.com.nepher.shared..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "br.com.nepher.identity..", "br.com.nepher.security..", "br.com.nepher.tenant..",
                        "br.com.nepher.audit..", "br.com.nepher.scheduling..", "br.com.nepher.inventory..",
                        "br.com.nepher.finance..")
                .check(PRODUCTION_CLASSES);
    }

    @Test
    void domainDoesNotDependOnWebLayer() {
        noClasses().that().resideInAPackage("..internal.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..internal.api..", "org.springframework.web..")
                .check(PRODUCTION_CLASSES);
    }
}
