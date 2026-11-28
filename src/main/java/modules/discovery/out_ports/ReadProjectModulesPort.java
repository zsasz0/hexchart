package modules.discovery.out_ports;

import modules.discovery.domain.ModuleRoot;

import java.util.List;

/** Outbound port (needed by discovery): reads sub-modules from the project's build descriptor. */
public interface ReadProjectModulesPort {
    List<ModuleRoot> readModules(String rootPath);
}
