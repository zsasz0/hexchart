package com.example.hexagonal.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/** Guide 2 section 8 starter rules, adapted to the user (provider) / payment (consumer) pair. */
class ModuleBoundariesTest {

    private static final String[] USER_CORE = {
            "..modules.user.domain..", "..modules.user.application..",
            "..modules.user.in_ports..", "..modules.user.out_ports.."};
    private static final String[] PAYMENT_CORE = {
            "..modules.payment.domain..", "..modules.payment.application..",
            "..modules.payment.in_ports..", "..modules.payment.out_ports.."};

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.example.hexagonal");
    }

    // The provider knows no consumer and not the composition root.
    @Test
    void userMustNotDependOnPaymentOrMain() {
        noClasses().that().resideInAPackage("..modules.user..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..modules.payment..", "..main..")
                .check(classes);
    }

    // Only Payment's ACL package may import User, and never the consumer core.
    @Test
    void onlyTheAclMayImportUser() {
        noClasses().that().resideInAPackage("..modules.payment..")
                .and().resideOutsideOfPackage("..modules.payment.adapters.outbound.useracl..")
                .should().dependOnClassesThat().resideInAPackage("..modules.user..")
                .check(classes);
    }

    // Cores contain no framework types (Guide 1 section 11, v5 guide section 5.3).
    @Test
    void userCoreIsFrameworkFree() {
        noClasses().that().resideInAnyPackage(USER_CORE)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta..")
                .check(classes);
    }

    @Test
    void paymentCoreIsFrameworkFree() {
        noClasses().that().resideInAnyPackage(PAYMENT_CORE)
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta..")
                .check(classes);
    }

    // The core never imports an adapter (Guide 1 section 1).
    @Test
    void coresNeverImportAdapters() {
        noClasses().that().resideInAnyPackage(
                        "..modules.user.domain..", "..modules.user.application..",
                        "..modules.user.in_ports..", "..modules.user.out_ports..",
                        "..modules.payment.domain..", "..modules.payment.application..",
                        "..modules.payment.in_ports..", "..modules.payment.out_ports..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..adapters..", "..main..")
                .check(classes);
    }

    @Test
    void moduleSlicesMustBeFreeOfCycles() {
        slices().matching("com.example.hexagonal.modules.(*)..")
                .should().beFreeOfCycles()
                .check(classes);
    }
}
