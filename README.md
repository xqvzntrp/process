# Process — Software 2.1.0-alpha.2

A dependency-free Java command-line tool for human and AI understanding of business
processes. It reads a restricted, descriptive BPMN vocabulary and produces
deterministic textual and graphical PDF representations, including documentation
and open questions. It describes processes without executing them.

**BPMN for structure. Documentation for knowledge. Open questions for uncertainty.**

## Start with the financial knowledge model

- [Global Financial System XML](examples/financial-system/global-financial-system.xml)
  is the authoritative working knowledge artifact.
- [Global Financial System printout](examples/financial-system/global-financial-system.txt)
  is generated from that XML for human and AI reading.
- [Project status](PROJECT-STATUS.md) records the current knowledge revision,
  unresolved questions, and instructions for resuming work.

The consolidated model covers nine subjects: commercial bank money creation,
bank balance sheets, interbank payments and settlement, loan repayment,
capital and liquidity, central bank operations, government borrowing and spending,
capital markets, and international finance. Its root groups related mechanisms;
it is not a chronological global workflow or a simulation. Individual models
remain in [examples/financial-system](examples/financial-system/), and seven
reference examples demonstrate the supported modeling profile in
[examples/references](examples/references/).

## Build and run

Requires JDK 21 or newer and Maven. Set `JAVA_HOME` to your JDK 21 installation
if needed. Run these commands from the project root, alongside `pom.xml`:

```sh
mvn clean package
java -cp target/classes local.dev.mavenproject7process.Main examples/financial-system/global-financial-system.xml
```

Generate the consolidated printout from the authoritative XML:

```sh
java -cp target/classes local.dev.mavenproject7process.Main examples/financial-system/global-financial-system.xml > examples/financial-system/global-financial-system.txt
```

For another model, substitute its XML path. With no arguments, `Main` loads
`examples/references/reference-001/001-order-intake.xml` relative to the working
directory and reports that choice on stderr. It does not automatically select the
latest financial model.

Business output is UTF-8 on stdout; application messages and diagnostics go to
stderr. Errors return a nonzero exit code. The application never modifies source
XML. Documentation preserves paragraphs, line breaks and relative indentation.

### PDF and combined output

```sh
java -cp target/classes local.dev.mavenproject7process.Main examples/references/reference-007/007-purchase-request-management.xml --pdf target/purchase.pdf
java -cp target/classes local.dev.mavenproject7process.Main examples/financial-system/global-financial-system.xml --text target/global.txt --pdf target/global.pdf
```

With only an XML argument, output remains textual on stdout. `--text` writes a
UTF-8 printout to a file; `--pdf` writes a PDF. Both options parse XML once and
share the same immutable model. File-output modes leave stdout empty; errors go
to stderr. Output directories must already exist. Existing generated outputs may
be replaced. The CLI rejects XML/BPMN output names, input aliases (including
symlinks/hard links), and colliding text/PDF destinations.

For the former viewer's two-argument style, use:

```sh
java -cp target/classes local.dev.mavenproject7process.Diagram model.xml target/model.pdf
```

PDFs use the accepted arrow-free guided design: fixed stage columns, compact
horizontal swimlanes, clickable FROM/NEXT relationships, independent subprocess
pages, collection directories, question registers and knowledge references.
There is one PDF renderer and no arrow-routing engine. Full names, IDs, flow
endpoints, conditions, documentation and questions remain in the registers.
Undefined subprocesses have their own pages. Standard PDF links support navigation
between pages and scopes.

PDFs use standard Helvetica and Courier with Windows-1252 text. Unsupported
Unicode is shown as explicit `[U+XXXX]` notation and measured before wrapping;
textual output remains UTF-8. Long card labels may abbreviate; full names remain
in the knowledge reference. See the [PDF design contract](PDF-DESIGN.md).

### NetBeans

Open this directory as a Maven project and select JDK 21 or newer. For the
consolidated model, open package `local.dev.mavenproject7process.launchers`,
right-click `GlobalFinancialSystemLauncher.java`, and choose **Run File**.
For a PDF, **Run File** on `GlobalFinancialSystemPdfLauncher.java`; it reads the
same authoritative XML and writes `target/global-financial-system.pdf`. The eight
existing launchers retain their textual behavior. Launchers expect
the project root as their working directory.

To use `Main` directly, select `local.dev.mavenproject7process.Main` as the main
class and set the Run arguments to the desired XML path. An empty argument list
uses the Order Intake fallback.

## Architecture

BPMN XML → `BpmnParser` → immutable `ProcessModel` → `TextualGenerator` / `PdfGenerator`.
The parser validates the supported profile; the model represents descriptive
structure and knowledge; independent generators produce text and PDF without
reading XML. One Maven project supplies both representations with no application
dependencies. Public Java APIs accept the same model; layout and PDF properties
stay outside it. See [architecture and API](ARCHITECTURE.md), the current
[alpha.2 release notes](RELEASE-2.1.0-alpha.2.md), and the historical
[model-refactoring report](REFACTORING-REPORT.md).

## Software and knowledge versions

The current development release is **2.1.0-alpha.2**, with Maven coordinates
`local.dev:mavenproject7process:2.1.0-alpha.2`. It adopts the guided design as the
only PDF renderer, removes the old routing/layout implementation, and uses
independent rendering state for every API call. `Main --pdf`, `Diagram`, the PDF
launcher and `new PdfGenerator().generate(model)` keep their existing interfaces.
The transitional `GuidedPdfMain` and `GuidedPdfGenerator` APIs have been removed;
use the standard CLI and byte-array API instead.

Software **2.0.0** remains a historical accepted baseline at tag `v2.0.0`.
The old graphical implementation and its geometry tests are preserved in Git
history. The alpha.1 transition is recorded at commit `a0ab38f`. See the
[2.0.0 release notes](RELEASE-2.0.0.md) and
[alpha.1 record](RELEASE-2.1.0-alpha.1.md) for their historical evidence.
Version 1.0 acceptance records remain unchanged. No release publication is implied
by this local version update.

Financial knowledge is revised independently of software. The consolidated
knowledge baseline is tagged `financial-knowledge-v1.0`; the current knowledge
revision is 1.3. See [Project status](PROJECT-STATUS.md) for its reference commit
and investigation priorities. Revision 1.3 explains funding availability through
collateral, pricing, exposure limits and operational readiness. A knowledge revision does not require a software
release or vocabulary change.

## Modeling and development boundaries

Read the [design baseline](DESIGN-BASELINE.md),
[supported BPMN profile](BPMN-SUBSET.md), and
[AI authoring guide](AI-AUTHORING-GUIDE.md) before authoring or revising models.
Prefer documentation over vocabulary expansion. Maintain stable identifiers and
record uncertainty as open questions.

The BPMN subset and open question extension are frozen. Preserve the dependency-free
Java architecture and permanent system printout capability. PDF rendering is now
part of this application. The old `processviewer` repository remains unchanged;
it can be archived separately in favor of this repository when authorized. Further scope
expansion requires explicit authorization. Modeling limitations do not
implicitly authorize software development.

## Verification and limits

The application checks its restricted profile and structural references, not full
BPMN semantics or economic correctness. Official BPMN XSD conformance remains
unverified. Financial examples contain scoped teaching assumptions, not universal
banking procedures.

[VERSION-1.0-BASELINE.txt](VERSION-1.0-BASELINE.txt) and
[RELEASE-TESTS.txt](RELEASE-TESTS.txt) preserve historical acceptance and verification
evidence. They do not certify subsequent knowledge revisions. Maven's test phase
runs dependency-free regression checks for all 18 examples (seven reference,
ten financial, one engineering). It verifies captured XML/text hashes, stored
printouts, repeated runs, invalid inputs, model invariants, CLI behavior and text
launchers. For an intentional model revision, review the regenerated printout
before updating its `src/test/resources/baseline.properties` entry.

`GraphicalChecks` verifies the accepted PDFs against alpha.1 byte hashes, checks
PDF cross-references and internal destinations, audits semantic content, and tests
sequential/concurrent reuse of the public API. CLI checks cover combined output,
compatibility adapters, the PDF launcher, source-file aliases and preservation of
existing outputs on parse failure. Unicode fallback tests verify content and
physical documentation width. There are no legacy geometry checks in the active
suite. All automated regression checks run through Java 21 and Maven, without
JUnit or other application/test dependencies.

Run `mvn test` or `mvn clean install`; the runner prints `PASS process regression`
and `PASS PDF regression`. Visual inspection remains necessary for card clipping,
overlap, typography and unusual models. This alpha does not claim exhaustive
visual certification or official BPMN XSD conformance.

### Engineering example

[Electrical Power Grid](examples/engineering/electrical-power-grid.xml) models generation and dispatch, real-time balancing, disturbance response and restoration as an educational abstraction, not an operational procedure. It demonstrates the recommended semantic ID convention in the authoring guide. The regression inventory now includes 18 examples (seven reference, ten financial and one engineering).
