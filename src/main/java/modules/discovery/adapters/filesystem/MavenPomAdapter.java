package modules.discovery.adapters.filesystem;

import modules.discovery.domain.ModuleRoot;
import modules.discovery.out_ports.ReadProjectModulesPort;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class MavenPomAdapter implements ReadProjectModulesPort {

    @Override
    public List<ModuleRoot> readModules(String rootPath) {
        Path root = Path.of(rootPath).toAbsolutePath().normalize();
        Path pom = root.resolve("pom.xml");
        if (Files.isRegularFile(pom)) {
            List<ModuleRoot> fromPom = parsePomModules(root, pom);
            if (!fromPom.isEmpty()) {
                return fromPom;
            }
            return List.of(new ModuleRoot("", root.toString()));
        }
        List<ModuleRoot> subDirs = new ArrayList<>();
        try (Stream<Path> children = Files.list(root)) {
            for (Path child : children.filter(Files::isDirectory).sorted(Comparator.comparing(Path::toString)).toList()) {
                if (Files.isRegularFile(child.resolve("pom.xml"))
                        || Files.isDirectory(child.resolve("src/main/java"))) {
                    subDirs.add(new ModuleRoot(child.getFileName().toString(), child.toString()));
                }
            }
        } catch (Exception ignored) {
            return List.of();
        }
        return subDirs;
    }

    private static List<ModuleRoot> parsePomModules(Path root, Path pom) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document doc = factory.newDocumentBuilder().parse(pom.toFile());
            NodeList nodes = doc.getElementsByTagName("module");
            List<ModuleRoot> modules = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                String name = nodes.item(i).getTextContent().trim();
                if (!name.isEmpty()) {
                    modules.add(new ModuleRoot(name, root.resolve(name).toString()));
                }
            }
            return modules;
        } catch (Exception e) {
            return List.of();
        }
    }
}
