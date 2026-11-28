package modules.discovery.application;

import modules.discovery.domain.ArchitectureKind;
import modules.discovery.domain.DiscoveryResult;
import modules.discovery.domain.ModuleRoot;
import modules.discovery.domain.SourceFile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ProjectDiscoveryServiceTest {

    @Test
    void returns_not_found_when_directory_missing() {
        ProjectDiscoveryService service = new ProjectDiscoveryService(
                new FakeFileTree(false, List.of()),
                root -> List.of()
        );
        DiscoveryResult result = service.discover("/missing");
        assertInstanceOf(DiscoveryResult.NotFound.class, result);
    }

    @Test
    void detects_microservices_when_multiple_maven_modules_exist() {
        ProjectDiscoveryService service = new ProjectDiscoveryService(
                new FakeFileTree(true, List.of(
                        new SourceFile("user-service", "User.java", "package com.ex; class User {}"),
                        new SourceFile("payment-service", "Payment.java", "package com.ex; class Payment {}")
                )),
                root -> List.of(
                        new ModuleRoot("user-service", "/p/user-service"),
                        new ModuleRoot("payment-service", "/p/payment-service")
                )
        );

        DiscoveryResult result = service.discover("/p");
        DiscoveryResult.Found found = assertInstanceOf(DiscoveryResult.Found.class, result);
        assertEquals(ArchitectureKind.MICROSERVICES, found.sources().kind());
        assertEquals(2, found.sources().javaFiles().size());
    }

    private record FakeFileTree(boolean exists, List<SourceFile> files)
            implements modules.discovery.out_ports.ReadJavaFilesPort {
        @Override public boolean directoryExists(String path) { return exists; }
        @Override public String directoryName(String path) { return "demo"; }
        @Override public List<SourceFile> readJavaFiles(String moduleName, String moduleRootPath) {
            return files.stream().filter(f -> f.moduleName().equals(moduleName)).toList();
        }
    }
}
