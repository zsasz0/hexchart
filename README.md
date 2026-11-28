# Hexagonal Diagram Generator (`prj3`)

Scans Java/Maven hexagonal projects (single hexagon, modular monolith, or multi-module microservices) and generates a self-contained, interactive **HTML + SVG** architecture diagram with an interactive **Inspector** panel and developer-authored descriptions.

---

## Architecture Overview

`prj3` itself is built as a **3-hexagon modular monolith** in Java 17 (enforced by ArchUnit tests in `ArchitectureTest`):

| Hexagon / Package | Role | Responsibilities |
|---|---|---|
| `modules.discovery` | **Provider** | Scans `pom.xml` (single or multi-module) and `src/main/java` to collect Maven modules and `.java` source files. |
| `modules.analysis` | **Consumer of `discovery` (ACL), Provider to `diagram`** | Parses Java types, classifies hexagonal roles, filters DTOs/entities/repositories/mappers, resolves `CALL` / `IMPL` / `CROSS` links, compacts large cores, and traces end-to-end request flows. |
| `modules.diagram` | **Consumer of `analysis` (ACL)** | Maps `ArchitectureSnapshot` into `DiagramModel`, loads/templates developer descriptions (`hexagonal-descriptions.json`), and renders interactive HTML+SVG (`modern` or `classic`) via CLI. |
| `main` | **Composition Root** | `CompositionRoot` and `App` — wires all three hexagons and their ACL adapters. |

### Ports Summary

- **`modules.discovery`**:
  - Inbound: `DiscoverProjectPort`
  - Outbound: `ReadProjectModulesPort`, `ReadJavaFilesPort`
- **`modules.analysis`**:
  - Inbound: `AnalyzeArchitecturePort`
  - Outbound: `LoadRawSourcesPort`
- **`modules.diagram`**:
  - Inbound: `GenerateDiagramPort`
  - Outbound: `LoadDiagramModelPort`, `SaveDiagramHtmlPort`, `LoadDescriptionsPort`, `SaveDescriptionsTemplatePort`

---

## Build & Test

Requires **Java 17+** and **Maven 3.8+**.

```bash
mvn test
mvn package
```

`mvn test` runs unit tests, integration tests (including generating diagrams for `prj3`, `prj1`, and `prj2` when present), and 9 ArchUnit architecture boundary checks.

---

## CLI Usage

```bash
java -jar target/hexagonal-diagram-generator-1.0.0.jar <project-dir> [options]
```

### Options

| Flag | Description | Default |
|---|---|---|
| `<project-dir>` | Path to the Java/Maven project root | *(required)* |
| `-o`, `--output <file.html>` | Output HTML file path | `<project-name>-hexagons.html` |
| `--title "<title>"` | Custom HTML `<title>` | `<projectName> hexagons` |
| `--style new\|old` | `new` (`modern`: docked ports, Cluster 2D, Inspector) or `old` (`classic`: 5-column layout) | `new` |
| `--descriptions <file.json>` | Path to a custom descriptions JSON file | `<project-dir>/hexagonal-descriptions.json` |
| `--init-descriptions` | Creates/updates `hexagonal-descriptions.json` with all discovered hexagons and components (preserving existing entries) | `false` |

### Examples

```bash
# Generate diagram with default modern style
java -jar target/hexagonal-diagram-generator-1.0.0.jar . -o prj3-hexagons.html

# Generate or update hexagonal-descriptions.json template alongside the diagram
java -jar target/hexagonal-diagram-generator-1.0.0.jar . -o prj3-hexagons.html --init-descriptions

# Generate using a custom descriptions file
java -jar target/hexagonal-diagram-generator-1.0.0.jar /path/to/app --descriptions docs/arch-desc.json -o app.html

# Generate classic 5-column style
java -jar target/hexagonal-diagram-generator-1.0.0.jar . --style old -o prj3-old.html
```

---

## Interactive Diagram Features (`--style new`)

- **Views & Layouts**:
  - **Details / Overview**: Switch between full component-level diagram and zoomed-out hexagon-to-hexagon overview.
  - **Vertical / Horizontal / Cluster 2D**: Vertical stack, horizontal row, or draggable 2D canvas with zoom/pan (`Fit`, `-`, `+`, mouse wheel, drag hexagon headers).
- **Compact / Detailed**:
  - **Detailed**: Shows all core services, domain types, method signatures, and endpoints.
  - **Compact**: Collapses each hexagon's core services and domain cards into a single **`Core (N)`** summary card (click `Core (N)` to expand an individual hexagon's core) and hides card method details.
- **Inspector Panel (`ⓘ` & `ⓘ Inspector`)**:
  - Click any **card** (port, adapter, core), any **`ⓘ`** button on a hexagon/card, or **`ⓘ Inspector`** in the toolbar to open the right-side Inspector panel.
  - Displays **Role**, **What it does**, **What it offers**, and **What it requests**, with clickable jump chips to navigate connected components.
- **Link Filters, Search & Flow Tracing**:
  - Toggle **Calls**, **Implements**, and **Cross-hexagon** arrows.
  - Live search box (`Filter ports or classes...`) highlights matching cards.
  - Click any **End-to-end request flow** pill at the bottom to highlight that full path.

---

## Developer-Authored Descriptions (`hexagonal-descriptions.json`)

While developing a project, developers can document each hexagon, port, adapter, and core component in `hexagonal-descriptions.json`:

1. Run `--init-descriptions` once to generate the template:
   ```bash
   java -jar target/hexagonal-diagram-generator-1.0.0.jar <project-dir> --init-descriptions
   ```
2. Fill in `role`, `description`, `offers`, and `requests` for any hexagon or component:
   ```json
   {
     "hexagons": {
       "analysis": {
         "role": "Core analysis engine",
         "description": "Parses Java sources, classifies hexagonal roles, and resolves links.",
         "offers": "ArchitectureSnapshot via AnalyzeArchitecturePort",
         "requests": "Raw Java sources via LoadRawSourcesPort"
       }
     },
     "components": {
       "analysis_AnalyzeArchitecturePort": {
         "name": "AnalyzeArchitecturePort",
         "hexagon": "analysis",
         "kind": "Inbound Port",
         "role": "",
         "description": "Triggers full hexagonal analysis for a target project directory.",
         "offers": "analyze(projectPath) -> AnalysisResult",
         "requests": ""
       }
     }
   }
   ```
3. Re-generate the diagram (`hexagonal-descriptions.json` is loaded automatically if present in `<project-dir>`):
   - **Filled** fields appear in the Inspector panel.
   - **Unfilled** `description` fields display **`No description provided yet.`**

---

## Project Conventions for Accurate Discovery

- **Source root**: Java files under `src/main/java` (`src/test/java` is ignored).
- **Single hexagon / Modular monolith**: One root `pom.xml`; each hexagon is a sub-package under `modules.<hexagonName>.*`.
- **Microservices**: Root `pom.xml` with `<modules>` (each sub-module becomes a hexagon).
- **Package → Role mapping**:
  - `.adapters.inbound` / `.adapter.inbound` → Driving adapter
  - `.in_ports` / `.port.inbound` / `.ports.inbound` → Inbound port (`interface`)
  - `.domain` / `.application` → Hexagon core
  - `.out_ports` / `.port.outbound` / `.ports.outbound` → Outbound port (`interface`)
  - `.adapters.outbound` / `.adapter.outbound` / `.adapters.*` → Driven adapter (or `ACL` if importing another hexagon's `in_ports` or calling a matching REST `.uri(...)`; `Placeholder` if unwired)
- **Filtered internal types**: `.dto`, `.entity`, `.repository`, `@Entity`, `JpaRepository`/`CrudRepository`, and standalone `*Mapper` classes are hidden from the diagram to reduce clutter.
