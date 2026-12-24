# Novamind – Automated Gherkin and BDD Test Scenario Generator

CSE443 OOAD Team Project – Murat Taş, Berat Yılmaz, Halil Buğra Şen

A desktop application that turns structured requirements (EARS sentences and user stories) into Gherkin
scenarios. It works offline and by fixed rules, so the same requirement always gives the same result.

![Requirement editor with generated Gherkin](docs/images/editor.png)

## Deliverables

- [Deliverable 1 – Requirements Analysis Document](Deliverable1.pdf)
- Source code: this repository

## Build and run

You need **JDK 17** and **Maven 3.8+**. The first build downloads the libraries.

```bash
mvn verify                              # compile, run all tests, check coverage, build the JAR
java -jar target/gherkin-generator.jar  # start the application
```

The JAR contains all libraries. JavaFX includes native code, so a JAR runs on the operating system on which it
was built (Windows, macOS or Linux).

The application keeps its data in `~/.gherkingen/`: `settings.properties`, `history.db` and `logs/`.
To use another folder, start it with `java -Dgherkingen.home=<folder> -jar …`.

## Use

1. Type a requirement, or choose **Insert example**.
2. Press **Generate scenarios** (Ctrl+Enter). **Validate** checks the requirement without generating.
3. **Copy to clipboard**, or **Export .feature…**. The **Traceability** tab shows which part of the requirement
   each step comes from.
4. **Import file…** processes a UTF-8 text file with a blank line between requirements. Lines that start with `#`
   are comments. The folder [`samples`](samples) has a file for each format.

| Pattern | Template |
| --- | --- |
| Ubiquitous | The \<system> shall \<response>. |
| Event-driven | When \<trigger>, the \<system> shall \<response>. |
| State-driven | While \<state>, the \<system> shall \<response>. |
| Unwanted behavior | If \<condition>, then the \<system> shall \<response>. |
| Optional feature | Where \<feature>, the \<system> shall \<response>. |
| Complex | A combination of the clauses above |
| User story | As a \<role>, I want \<capability>, so that \<benefit>. |

## Architecture

Each subsystem of the Software Design Document is one package under `edu.cse443.gherkingen`.

| Package | Subsystem | May use |
| --- | --- | --- |
| `ui` | UserInterface (JavaFX) | `app`, `domain` |
| `app` | ApplicationControl: services, background thread, `ApplicationContext` | all lower packages |
| `pipeline` | ProcessingPipeline | `parsing`, `generation`, `domain` |
| `parsing` | ParsingAndAdaptation | `domain` |
| `generation` | ScenarioGeneration | `domain` |
| `input` | RequirementInput | `domain` |
| `output` | OutputFormatting | `domain` |
| `persistence` | Persistence (SQLite, settings) | `domain` |
| `domain` | DomainModel | – |

`ArchitectureTest` fails the build if a package breaks these rules.

| Pattern | Where | Purpose |
| --- | --- | --- |
| Chain of Responsibility | `ProcessingStage` and its five stages | Each stage handles one concern and passes the requirement on or stops |
| Adapter | `FormatAdapter`, `EarsRequirementAdapter`, `UserStoryAdapter` | Converts each format into one `RequirementModel` |
| Builder | `ScenarioBuilder` | Assembles a scenario step by step and refuses incomplete ones |
| Strategy | `FlowStrategy` (7 classes), `ScenarioFormatter` | One class for each kind of scenario or output format |
| Visitor | `SyntaxNodeVisitor` | JSON, tree display and phrasing without changing the nodes |
| Facade, Repository, Null Object | services in `app`, `HistoryRepository`, `NullHistoryRepository` | Simple access; storage can be switched off |

**Adding a requirement format:** write one `FormatHandler` and one `FormatAdapter`, then register the handler in
`ApplicationContext`. `ExtensibilityTest` does this with a third format and changes nothing in `generation`.

## Tests

`mvn verify` runs unit tests, tests of the services with a real database, and tests that operate the window. The
window tests are skipped if there is no display. The coverage report is `target/site/jacoco/index.html`; the build
fails below 80 % coverage outside `ui`.

| Success criterion of the RAD | Test |
| --- | --- |
| O-1: 40 valid requirements give scenarios | `ReferenceSetTest`, `reference-valid.txt` |
| O-2: the Cucumber parser accepts all output | `ReferenceSetTest`, `OutputTest` |
| O-3: 20 defective requirements are explained | `ReferenceSetTest`, `reference-defective.txt` |
| O-4: unwanted behavior and limits give non-normal scenarios | `ReferenceSetTest` |
| O-5: a third format needs no change in `generation` | `ExtensibilityTest` |
| Scenarios in RAD Section 3.4.1 | `GoldenScenarioTest`, `ServiceTest`, `UserInterfaceTest` |

The second half of O-2 (the team judges at least 80 % of the scenarios usable) needs a review by people.

## Design notes

The code follows the RAD and the SDD. These details differ or had to be decided:

- **`GenerationOptions`, `FormatChoice`, `AppSettings` and `RecordSummary` are in `domain`.** The SDD places
  `GenerationOptions` in `app`, but `pipeline` and `domain` also use it, which would create a dependency cycle
  (DG-2).
- **`RequirementFormat` is a class with constants, not an `enum`.** An `enum` would have to be edited for every new
  format, which contradicts NFR-13.
- **`SubmittedRequirement`** is an additional subclass of `Requirement` for text that is not parsed yet.
- **The feature text does not contain the requirement identifier.** Each submission gets a new identifier (FR-7),
  so the text would differ between two identical requests (NFR-7). The window, the history and the trace report
  show the identifier.
- **A consistency finding (FR-23) is a warning** and does not stop processing.
- **"for 15 minutes" is a duration, "every 5 minutes" an interval;** neither is a numeric limit. "within 2 seconds",
  "exceeds 10 MB" and "three times" are limits and give boundary scenarios.
- **Only successful generations are stored in the history,** together with their warnings.

The rules use word lists. A sentence with unusual grammar still gives valid Gherkin, but its wording may need
editing.

## Libraries

See [THIRD-PARTY-LICENSES.md](THIRD-PARTY-LICENSES.md).
