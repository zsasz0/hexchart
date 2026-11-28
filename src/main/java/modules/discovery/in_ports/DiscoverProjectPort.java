package modules.discovery.in_ports;

import modules.discovery.domain.DiscoveryResult;

/** Inbound port: discovers Maven modules and Java source files under a project root. */
public interface DiscoverProjectPort {
    DiscoveryResult discover(String rootPath);
}
