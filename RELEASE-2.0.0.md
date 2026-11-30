# Process — Software 2.0.0

Accepted: 2026-11-30. Maven coordinates:
`local.dev:mavenproject7process:2.0.0`. Requires JDK 21 and Maven.

This release establishes the unified architecture for human and AI understanding
of processes through text and PDF. The user accepted the reviewed consolidation
at `8fc4812`, selected version 2.0.0 as the architectural milestone, and authorized
release documentation, verification and merging into local `main`.

## Architecture and capabilities

BPMN XML → `BpmnParser` → immutable `ProcessModel` →
`TextualGenerator` / `PdfGenerator`.

One repository, Maven project, conceptual model and XML interpretation
implementation supply both representations. The model is descriptive,
non-executable and independent of XML processing and presentation. Both generators
accept the same model, and combined CLI generation parses once. Layout and PDF
serialization remain presentation details. There are no external application
library dependencies; the JAR uses only `java.base` and `java.xml`.

Public APIs:

```java
var model = new BpmnParser().parse(java.nio.file.Path.of("model.xml"));
String text = new TextualGenerator().generate(model);
byte[] pdf = new PdfGenerator().generate(model);
```

## Usage and compatibility

```sh
mvn clean install
java -cp target/classes local.dev.mavenproject7process.Main model.xml
java -cp target/classes local.dev.mavenproject7process.Main model.xml --pdf target/model.pdf
java -cp target/classes local.dev.mavenproject7process.Main model.xml --text target/model.txt --pdf target/model.pdf
```

The existing no-argument example fallback, textual stdout, all eight text
launchers, documentation formatting, open questions, IDs and scope rules are
preserved. NetBeans **Run File** on `GlobalFinancialSystemPdfLauncher` generates
`target/global-financial-system.pdf`. `Diagram input.xml output.pdf` remains a
compatibility adapter under the process package. Output directories must exist;
the CLI rejects XML/BPMN output filenames and aliases of the input.

The new JAR is `target/mavenproject7process-2.0.0.jar`, installed under the 2.0.0
Maven coordinates. Java API consumers must select this artifact version instead
of the earlier `1.0-SNAPSHOT`. Class packages and model API signatures are unchanged
from the accepted consolidation. The old viewer artifact is not required.

## Release verification

Run against the release version:

- `mvn clean install`: BUILD SUCCESS; 210 textual plus 2,553 graphical checks
  passed (2,763 total), including CLI and launchers.
- All seven reference and ten financial textual outputs match their stored
  printouts and pre-refactoring hashes; repeated executions are identical.
- Independent PDF reading/rendering checks at release acceptance covered all 17
  PDFs / 54 pages. All 2,178 content checks passed. All 30,646 word boxes were
  inside page bounds, with no overlaps above the verifier's threshold. These are
  recorded acceptance results, separate from the Java Maven suites.
- Release PDF hashes match the accepted consolidation's verification manifest;
  the version change makes no graphical change. The representative visual reviews
  recorded for that consolidation remain applicable to these identical PDFs.
- All 29 original viewer diagram geometries continue to match their captured
  hashes. Undefined subprocess placeholder pages remain included.
- The installed release JAR operates independently of the old viewer. Production
  code and knowledge artifacts are unchanged from `8fc4812` for this versioning
  step. Historical 1.0 acceptance files and the knowledge baseline tag are retained.

The test runner is dependency-free Java, invoked by Maven's test-phase exec goal;
no JUnit dependency is added. All retained automated verification is Java-only.
For visual review, generate PDFs with the Java CLI or launcher and open them in
a standard PDF reader.

## Knowledge and limitations

Financial knowledge remains revision **1.3**, with nine subjects and 35 XML open
questions. No financial/reference XML or stored printout is changed. Software
versions do not imply a new knowledge revision or acceptance of economic claims.

Existing limits remain: Windows-1252 PDF text, textual lane registers rather than
swimlanes, large variable-size pages, heuristic layout/table formatting and no
success guarantee for arbitrary complex/large graphs. Textual output is UTF-8.
Full BPMN/XSD conformance is unverified; this is a descriptive BPMN-inspired
profile. See `ARCHITECTURE.md` and the historical consolidation report for scope.

## Local release and repository boundaries

The accepted consolidation and release changes are merged into local `main`.
The previous 1.1.0 recommendation is superseded by the accepted 2.0.0 milestone;
review-time reports retain that history. The local release tag is `v2.0.0`.

No remote push, hosted release, viewer modification, archival or deletion is
included. Both repository histories and the existing knowledge tag are preserved.
A future separately authorized archival can retain an all-refs viewer backup,
add a redirect notice to the accepted process release, then archive the viewer
without deleting its history. Future coordinated software development belongs in
`process`; knowledge modeling can continue against this accepted foundation.
