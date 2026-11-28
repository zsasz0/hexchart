package modules.analysis.adapters.discovery;

import modules.analysis.domain.SourceLoadResult;
import modules.analysis.out_ports.LoadRawSourcesPort;
import modules.discovery.domain.DiscoveryResult;
import modules.discovery.in_ports.DiscoverProjectPort;

/**
 * Analysis-side ACL adapter: the ONLY package in modules.analysis allowed to import
 * modules.discovery (and only its public inbound port and domain types).
 */
public final class DiscoveryToAnalysisAdapter implements LoadRawSourcesPort {

    private final DiscoverProjectPort discoverPort;
    private final DiscoveryAnalysisMapper mapper;

    public DiscoveryToAnalysisAdapter(DiscoverProjectPort discoverPort, DiscoveryAnalysisMapper mapper) {
        this.discoverPort = discoverPort;
        this.mapper = mapper;
    }

    @Override
    public SourceLoadResult loadRawSources(String projectPath) {
        try {
            DiscoveryResult res = discoverPort.discover(projectPath);
            if (res instanceof DiscoveryResult.Found found) {
                return new SourceLoadResult.Loaded(mapper.toAnalysisInput(found.sources()));
            }
            if (res instanceof DiscoveryResult.NotFound nf) {
                return new SourceLoadResult.NotFound(nf.path());
            }
            if (res instanceof DiscoveryResult.Empty empty) {
                return new SourceLoadResult.Unavailable("No Java sources found under " + empty.path());
            }
            if (res instanceof DiscoveryResult.Failed failed) {
                return new SourceLoadResult.Unavailable(failed.reason());
            }
            return new SourceLoadResult.Unavailable("Unknown discovery result");
        } catch (RuntimeException ex) {
            return new SourceLoadResult.Unavailable(ex.getMessage());
        }
    }
}
