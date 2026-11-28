package modules.discovery.out_ports;

import modules.discovery.domain.SourceFile;

import java.util.List;

/** Outbound port (needed by discovery): reads Java source files from a module directory. */
public interface ReadJavaFilesPort {
    boolean directoryExists(String path);
    String directoryName(String path);
    List<SourceFile> readJavaFiles(String moduleName, String moduleRootPath);
}
