# BPMN Process Understanding

A dependency-free Java command-line tool for human and AI understanding of business
processes. It reads a restricted, descriptive BPMN vocabulary and produces a
deterministic textual representation, including documentation and open questions.
It does not execute processes or provide a graphical viewer.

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

### NetBeans

Open this directory as a Maven project and select JDK 21 or newer. For the
consolidated model, open package `local.dev.mavenproject7process.launchers`,
right-click `GlobalFinancialSystemLauncher.java`, and choose **Run File**.
The other launchers run their named examples without arguments. Launchers expect
the project root as their working directory.

To use `Main` directly, select `local.dev.mavenproject7process.Main` as the main
class and set the Run arguments to the desired XML path. An empty argument list
uses the Order Intake fallback.

## Architecture

BPMN XML → `BpmnParser` → immutable `ProcessModel` → `TextualGenerator`.
The parser validates the supported profile; the model represents descriptive
structure and knowledge; the generator produces the permanent printout without
reading XML. The CLI and existing launchers use the same pipeline. Public Java
APIs are available in the existing Maven artifact for later viewer integration.
See [architecture and API](ARCHITECTURE.md) and the
[refactoring report](REFACTORING-REPORT.md).

## Software and knowledge versions

Software Version 1.0 is the accepted historical core baseline. The BPMN-aligned
architecture is an authorized refactoring on a dedicated branch awaiting review.
The Maven artifact still uses the existing `1.0-SNAPSHOT` version. Example launchers were subsequently
added with explicit approval; the preserved Version 1.0 baseline remains a
historical snapshot.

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
Java architecture and permanent system printout capability. Viewer development is
deferred; this phase prepares a shared Java model/parser API only. Further scope
expansion requires demonstrated need and explicit user approval; modeling
limitations are observations, not automatic development tasks.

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
