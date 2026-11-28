package modules.analysis.out_ports;

import modules.analysis.domain.SourceLoadResult;

/** Outbound port (needed by analysis): loads raw Java source units to analyze. */
public interface LoadRawSourcesPort {
    SourceLoadResult loadRawSources(String projectPath);
}
