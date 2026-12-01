# Process — Software 2.1.0-alpha.1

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

PDFs retain the viewer's layered orthogonal layout, one variable-size page per
scope, two-column documentation/question/lane/flow registers and continuation
layers. Undefined subprocesses have explicit placeholder pages. Lanes are listed
in registers, not graphical swimlanes. Use fit-to-width/zoom for long pages.
PDF text supports Windows-1252; unsupported characters produce an error without
changing requested output files. Textual output remains UTF-8.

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
[consolidation report](UNIFICATION-REPORT.md), and the historical
[model-refactoring report](REFACTORING-REPORT.md).

## Software and knowledge versions

Software **2.0.0** is the accepted unified application: one immutable conceptual
model, one BPMN parser, and textual/PDF representations. Maven coordinates are
`local.dev:mavenproject7process:2.0.0`. See the
[2.0.0 release notes](RELEASE-2.0.0.md) for verification, compatibility and limits.
The reviewed consolidation is accepted for local `main`; publishing and archiving
the old viewer are separate actions that have not been performed.

Software Version 1.0 remains the preserved historical textual baseline. Earlier
refactoring reports describe their review-time versions and recommendations;
the accepted 2.0.0 release supersedes the proposed 1.1.0 numbering. Financial
knowledge is versioned separately, and historical acceptance files stay unchanged.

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
now runs dependency-free regression checks against all seven reference and ten financial examples, captured pre-refactor output hashes,
repeated runs, invalid inputs, public model invariants, CLI behavior and launchers.
Run `mvn test` or `mvn clean install`; the test runner prints `PASS process
regression`. There is no JUnit dependency. See the refactoring report for results
and coverage limits. For an intentional model revision, review the regenerated
printout and update the affected `src/test/resources/baseline.properties` entry
only after checking the changed knowledge and output.

For graphical verification, Maven runs `GraphicalChecks` after the textual suite.
It checks deterministic bytes, PDF structure and cross-reference offsets, scoped
knowledge content, migrated geometry, CLI generation and overwrite protection.
All automated regression checks are written in Java and run through Maven with
JDK 21. No additional verification runtime is required. Generate PDFs using the
CLI or PDF launcher above, then open them in a standard PDF reader to inspect
routing, labels, lanes and documentation. Visual inspection remains necessary;
automated checks do not certify all possible diagrams or BPMN conformance.

## Guided PDF — 2.1.0-alpha.1 candidate

An additive, arrow-free PDF renderer is available through `GuidedPdfMain`.
After building, generate a guided document with:

```sh
java -cp target/classes local.dev.mavenproject7process.GuidedPdfMain examples/engineering/electrical-power-grid.xml target/electrical-power-grid-guided.pdf
```

The guided CLI protects XML/BPMN sources and uses atomic output replacement.
Unsupported Unicode uses explicit `[U+XXXX]` notation, measured before wrapping.
`mvn test` also runs guided-renderer checks for all 18 examples, deterministic
bytes, PDF destinations, overwrite protection and Unicode fallback layout.

See [design contract](GUIDED-PDF-DESIGN.md) and [candidate release notes](RELEASE-2.1.0-alpha.1.md) for invocation, validation and remaining limitations. The accepted 2.0.0 baseline remains unchanged.

### Engineering example

[Electrical Power Grid](examples/engineering/electrical-power-grid.xml) models generation and dispatch, real-time balancing, disturbance response and restoration as an educational abstraction, not an operational procedure. It demonstrates the recommended semantic ID convention in the authoring guide. The regression inventory now includes 18 examples (seven reference, ten financial and one engineering).
