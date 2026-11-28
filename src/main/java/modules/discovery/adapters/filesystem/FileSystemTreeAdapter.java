package modules.discovery.adapters.filesystem;

import modules.discovery.domain.SourceFile;
import modules.discovery.out_ports.ReadJavaFilesPort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class FileSystemTreeAdapter implements ReadJavaFilesPort {

    @Override
    public boolean directoryExists(String path) {
        return path != null && Files.isDirectory(Path.of(path));
    }

    @Override
    public String directoryName(String path) {
        Path p = Path.of(path).toAbsolutePath().normalize();
        Path fileName = p.getFileName();
        return fileName != null ? fileName.toString() : p.toString();
    }

    @Override
    public List<SourceFile> readJavaFiles(String moduleName, String moduleRootPath) {
        Path javaRoot = Path.of(moduleRootPath, "src", "main", "java");
        if (!Files.isDirectory(javaRoot)) {
            return List.of();
        }
        List<SourceFile> result = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(javaRoot)) {
            List<Path> javaFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
            for (Path file : javaFiles) {
                String rel = javaRoot.relativize(file).toString().replace('\\', '/');
                String content = Files.readString(file, StandardCharsets.UTF_8);
                result.add(new SourceFile(moduleName == null ? "" : moduleName, rel, content));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed reading Java sources under " + javaRoot, e);
        }
        return result;
    }
}
