# Architecture

hexchart is itself built as a **3-hexagon modular monolith** in Java 17 (enforced by ArchUnit tests in `ArchitectureTest`):

| Hexagon / Package | Role | Responsibilities |
|---|---|---|
| `modules.discovery` | **Provider** | Scans `pom.xml` (single or multi-module) and `src/main/java` to collect Maven modules and `.java` source files. |
| `modules.analysis` | **Consumer of `discovery` (ACL), Provider to `diagram`** | Parses Java types, classifies hexagonal roles, filters DTOs/entities/repositories/mappers, resolves `CALL` / `IMPL` / `CROSS` links, compacts large cores, and traces end-to-end request flows. |
| `modules.diagram` | **Consumer of `analysis` (ACL)** | Maps `ArchitectureSnapshot` into `DiagramModel`, loads/templates developer descriptions (`hexagonal-descriptions.json`), and renders interactive HTML+SVG (`modern` or `classic`) via CLI. |
| `main` | **Composition Root** | `CompositionRoot` and `App` — wires all three hexagons and their ACL adapters. |

## Ports Summary

- **`modules.discovery`**:
  - Inbound: `DiscoverProjectPort`
  - Outbound: `ReadProjectModulesPort`, `ReadJavaFilesPort`
- **`modules.analysis`**:
  - Inbound: `AnalyzeArchitecturePort`
  - Outbound: `LoadRawSourcesPort`
- **`modules.diagram`**:
  - Inbound: `GenerateDiagramPort`
  - Outbound: `LoadDiagramModelPort`, `SaveDiagramHtmlPort`, `LoadDescriptionsPort`, `SaveDescriptionsTemplatePort`

## Data flow

```
project dir
   │
   ▼
discovery ──► ProjectSources ──► analysis ──► ArchitectureSnapshot
                                                    │
                                                    ▼
                                                 diagram ──► HTML + SVG
```

## Boundary rules (ArchUnit)

`ArchitectureTest` enforces:

- hexagons only talk to each other through their `in_ports` / `out_ports`
- `domain` and `application` never depend on `adapters`
- adapters depend on ports, never the reverse
- cross-hexagon access goes through an ACL adapter
- `main` is the only package allowed to know every hexagon

## Build & test

Requires **Java 17+** and **Maven 3.8+**.

```bash
mvn test      # unit tests, integration tests, 9 ArchUnit boundary checks
mvn package   # builds target/hexchart-1.0.0.jar
```

`mvn test` runs unit tests, integration tests (including generating diagrams for `prj3`, `prj1`, and `prj2` when present), and 9 ArchUnit architecture boundary checks.
