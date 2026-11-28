package architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("main", "modules");
    }

    @Test
    void discovery_does_not_know_analysis_diagram_or_main() {
        noClasses().that().resideInAPackage("modules.discovery..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("modules.analysis..", "modules.diagram..", "main..")
                .check(classes);
    }

    @Test
    void analysis_does_not_know_diagram_or_main() {
        noClasses().that().resideInAPackage("modules.analysis..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("modules.diagram..", "main..")
                .check(classes);
    }

    @Test
    void diagram_does_not_know_discovery_or_main() {
        noClasses().that().resideInAPackage("modules.diagram..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("modules.discovery..", "main..")
                .check(classes);
    }

    @Test
    void only_analysis_acl_imports_discovery() {
        noClasses().that().resideInAPackage("modules.analysis..")
                .and().resideOutsideOfPackage("modules.analysis.adapters.discovery..")
                .should().dependOnClassesThat().resideInAPackage("modules.discovery..")
                .check(classes);
    }

    @Test
    void only_diagram_acl_imports_analysis() {
        noClasses().that().resideInAPackage("modules.diagram..")
                .and().resideOutsideOfPackage("modules.diagram.adapters.analysis..")
                .should().dependOnClassesThat().resideInAPackage("modules.analysis..")
                .check(classes);
    }

    @Test
    void acl_adapters_only_use_provider_ports_and_domain() {
        noClasses().that().resideInAPackage("modules.analysis.adapters.discovery..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("modules.discovery.application..", "modules.discovery.adapters..")
                .check(classes);
        noClasses().that().resideInAPackage("modules.diagram.adapters.analysis..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("modules.analysis.application..", "modules.analysis.adapters..")
                .check(classes);
    }

    @Test
    void cores_never_import_their_own_adapters() {
        noClasses().that().resideInAnyPackage(
                        "modules.discovery.domain..", "modules.discovery.application..",
                        "modules.discovery.in_ports..", "modules.discovery.out_ports..")
                .should().dependOnClassesThat().resideInAPackage("modules.discovery.adapters..")
                .check(classes);
        noClasses().that().resideInAnyPackage(
                        "modules.analysis.domain..", "modules.analysis.application..",
                        "modules.analysis.in_ports..", "modules.analysis.out_ports..")
                .should().dependOnClassesThat().resideInAPackage("modules.analysis.adapters..")
                .check(classes);
        noClasses().that().resideInAnyPackage(
                        "modules.diagram.domain..", "modules.diagram.application..",
                        "modules.diagram.in_ports..", "modules.diagram.out_ports..")
                .should().dependOnClassesThat().resideInAPackage("modules.diagram.adapters..")
                .check(classes);
    }

    @Test
    void cores_have_no_io_or_xml_dependencies() {
        noClasses().that().resideInAnyPackage(
                        "modules.discovery.domain..", "modules.discovery.application..",
                        "modules.analysis.domain..", "modules.analysis.application..",
                        "modules.diagram.domain..", "modules.diagram.application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("java.nio.file..", "javax.xml..", "org.w3c.dom..")
                .check(classes);
    }

    @Test
    void modules_are_free_of_cycles() {
        slices().matching("modules.(*)..").should().beFreeOfCycles().check(classes);
    }
}
