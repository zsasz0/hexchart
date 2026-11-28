# hexchart

Generate interactive HTML+SVG diagrams of hexagons, ports and adapters from Java/Maven hexagonal projects.

hexchart scans a Java/Maven project that uses hexagonal architecture (ports and adapters) and writes a single self-contained HTML file: a zoomable, clickable diagram of your hexagons, ports, adapters and request flows. Because it is generated from your sources, it stays current as the code changes. It works with a single hexagon, a modular monolith, or multi-module microservices.

![hexchart details view: hexagons, ports, adapters and cross-hexagon links](docs/details-view.png)

*Details view: driving and driven adapters, inbound and outbound ports, hexagon cores, and cross-hexagon links — generated from the [example project](#example).*

![hexchart overview: hexagon-to-hexagon view with ACL arrows](docs/overview.png)

*Overview: each hexagon is one module or service; purple arrows are cross-hexagon calls through an ACL.*

## Contents

- [Requirements](#requirements)
- [Quick start](#quick-start)
- [Usage](#usage)
- [Features](#features)
- [Example](#example)
- [Descriptions](#descriptions)
- [Project conventions](#project-conventions)
- [Development](#development)
- [License](#license)

## Requirements

- Java 17+
- Maven 3.8+

## Quick start

```bash
git clone https://github.com/zsasz0/hexchart.git
cd hexchart
mvn package
java -jar target/hexchart-1.0.0.jar /path/to/your-project -o diagram.html
```

Open `diagram.html` in a browser.

## Usage

```bash
java -jar target/hexchart-1.0.0.jar <project-dir> [options]
```

| Flag | Description | Default |
|---|---|---|
| `<project-dir>` | Path to the Java/Maven project root | required |
| `-o`, `--output <file.html>` | Output HTML file | `<project-name>-hexagons.html` |
| `--title "<title>"` | HTML `<title>` | `<projectName> hexagons` |
| `--style new\|old` | `new`: docked ports, Cluster 2D, Inspector. `old`: classic 5-column layout | `new` |
| `--descriptions <file.json>` | Custom descriptions file | `<project-dir>/hexagonal-descriptions.json` |
| `--init-descriptions` | Create or update `hexagonal-descriptions.json` with all discovered hexagons and components, keeping existing entries | `false` |

Examples:

```bash
# Default (modern) style
java -jar target/hexchart-1.0.0.jar . -o my-app.html

# Create or update the descriptions template
java -jar target/hexchart-1.0.0.jar . -o my-app.html --init-descriptions

# Custom descriptions file
java -jar target/hexchart-1.0.0.jar /path/to/app --descriptions docs/arch-desc.json -o app.html

# Classic layout
java -jar target/hexchart-1.0.0.jar . --style old -o my-app-classic.html
```

## Features

These apply to the default `--style new`.

| Feature | What it does |
|---|---|
| Details / Overview | Full component-level diagram, or a zoomed-out hexagon-to-hexagon view |
| Layouts | Vertical, horizontal, or Cluster 2D: a draggable canvas with zoom and pan (`Fit`, `-`, `+`, mouse wheel, drag hexagon headers) |
| Compact mode | Collapses each hexagon's core into one `Core (N)` card and hides method details. Click the card to expand that hexagon |
| Inspector | Click any card, `ⓘ` button, or the toolbar's `ⓘ Inspector` to see a component's role, what it does, what it offers and what it requests, with chips to jump to connected components |
| Link filters | Toggle Calls, Implements and Cross-hexagon arrows |
| Search | The filter box highlights matching ports and classes |
| Flow tracing | Click an End-to-end request flow pill at the bottom to highlight the full path |

## Example

[`examples/user-payment-hexagonal`](examples/user-payment-hexagonal) is a small Spring Boot project to try hexchart on. It is a simple modular monolith with **two modules**: `payment` (consumer) and `user` (provider).

`payment` needs something from `user` — does this user exist, and what is their name and email — but it must not import the User module. So `payment` declares its own outbound ports (`UserReferencePort`, `UserProfilePort`) and implements both with a single **ACL adapter**, `UserAclAdapter`, which calls User's public `GetUserPort` in-process. That ACL is the purple arrow between the two hexagons in the overview.

Generate both views from the example:

```bash
mvn package
java -jar target/hexchart-1.0.0.jar examples/user-payment-hexagonal -o diagram.html
```

**Details view** — the full component-level diagram:

![hexchart details view: hexagons, ports, adapters and cross-hexagon links](docs/details-view.png)

**Overview** — zoomed out to hexagon level, with the ACL arrow between Payment and User:

![hexchart overview: hexagon-to-hexagon view with ACL arrows](docs/overview.png)

The empty `Example` hexagon is the application's root package (`com.example`), which hexchart also renders as a hexagon because it holds the Spring Boot entry point.

## Descriptions

Document your hexagons and components in `hexagonal-descriptions.json` in the project root. It is loaded automatically.

1. Generate the template:

   ```bash
   java -jar target/hexchart-1.0.0.jar <project-dir> --init-descriptions
   ```

2. Fill in `role`, `description`, `offers` and `requests`:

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

3. Regenerate the diagram. Filled fields show up in the Inspector. Empty descriptions show "No description provided yet."

## Project conventions

hexchart classifies code by package name. Only `src/main/java` is scanned.

**Layout**

- Single hexagon or modular monolith: one root `pom.xml`, with each hexagon as a sub-package under `modules.<hexagonName>.*`.
- Microservices: a root `pom.xml` with `<modules>`; each sub-module becomes a hexagon.

**Package to role**

| Package | Role |
|---|---|
| `.adapters.inbound`, `.adapter.inbound` | Driving adapter |
| `.in_ports`, `.port.inbound`, `.ports.inbound` | Inbound port (`interface`) |
| `.domain`, `.application` | Hexagon core |
| `.out_ports`, `.port.outbound`, `.ports.outbound` | Outbound port (`interface`) |
| `.adapters.outbound`, `.adapter.outbound`, `.adapters.*` | Driven adapter |

A driven adapter is shown as an ACL if it imports another hexagon's `in_ports` or calls a matching REST `.uri(...)`, and as a Placeholder if it isn't wired to anything.

Hidden to reduce clutter: `.dto`, `.entity` and `.repository` packages, `@Entity` classes, `JpaRepository` / `CrudRepository`, and standalone `*Mapper` classes.

If your diagram comes out empty, check your package names against the table above.

## Development

```bash
mvn test      # unit and integration tests, plus 9 ArchUnit boundary checks
mvn package   # builds target/hexchart-1.0.0.jar
```

Run `mvn test` before opening a pull request. For how hexchart is structured internally (hexagons, ports, boundaries), see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## License

TODO: add a license.
