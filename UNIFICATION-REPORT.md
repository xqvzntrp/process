# Unified Process application — consolidation report

Historical implementation/review report for commit `8fc4812`. On 2026-11-30 the
user accepted the consolidation and selected Software **2.0.0**, superseding the
1.1.0 recommendation below. See [RELEASE-2.0.0.md](RELEASE-2.0.0.md) for the accepted
local release and merge. Statements below about pending review and no merge
record the state at the time this report was originally written.

Recorded 2026-11-30. Branch: `refactor/unified-process-architecture`, based on
`6e4fbcd` (the model-refactoring branch). No merge or push was performed.
`main` remains at `84a91b999eef4f6bf9a3d99c51242d474dfad04e`.

## Result and previous architecture

`process` now supplies text and PDF from one immutable model in one Maven project:

**BPMN XML → BpmnParser → ProcessModel → TextualGenerator / PdfGenerator**

Previously `process` provided profile validation, the conceptual model and textual
output. The separate viewer's `Diagram.java` loaded DOM again, performed its own
partial vocabulary/reference checks, laid out diagrams and serialized PDF. Its
Maven-configured `Mavenproject7viewer` main class only printed “Hello World”; the
real PDF entry point was `Diagram`. Its PDF launcher used absolute machine paths
and its example XML was a separate knowledge copy.

Only rendering/layout/register/serialization responsibilities were migrated.
Viewer XML loading, validation and DOM traversal were not copied. The unified
application has one parser, one model, two independent generators, no viewer
artifact dependency and no external application libraries. The existing parser,
model, textual generator, Maven coordinates and financial knowledge are unchanged.

## Decisions and public API

- `PdfGenerator.generate(ProcessModel)` returns PDF 1.4 bytes. Private per-call
  rendering state keeps coordinates, fonts, page sizes, layout, routing and PDF
  writing outside the model. It interprets no XML and does no file I/O.
- Preserve the mature viewer's containment grid, layered graph layout, cyclic-graph
  fallback, obstacle-aware orthogonal routes, type-specific shapes and two-column
  registers. Keep these related presentation details in one class rather than
  introduce a framework or a parallel graph model.
- `Main` parses once, then supplies that exact model to the requested generators.
  It handles filenames, diagnostics and atomic per-file replacement. Both
  representations finish before either output is written; the pair is not a
  filesystem transaction if a later write fails.
- Preserve the immutable BPMN-inspired hierarchy and all existing profile rules.
  No coordinates, layout flags or presentation dependencies enter `ProcessModel`.
  Sequence flows remain directed ordering relations; rendering never executes
  conditions or infers missing process knowledge.
- Use explicit register-row types rather than an `@` sentinel, preserving literal
  authored characters. Built-in Helvetica/Courier metrics keep width fitting
  deterministic without installed fonts or a display server.

```java
var model = new BpmnParser().parse(java.nio.file.Path.of("model.xml"));
String text = new TextualGenerator().generate(model);
byte[] pdf = new PdfGenerator().generate(model);
```

The PDF API can throw `IllegalArgumentException` for unsupported rendered
characters and `IllegalStateException` for unroutable graphs. Library callers own
file writes; the CLI applies source/output protection. No Java API from the
existing model refactoring was removed or changed.

## Files created, modified and migrated

Created:

- `src/main/java/local/dev/mavenproject7process/PdfGenerator.java`: migrated layout,
  drawing, registers and PDF writer from viewer `Diagram.java`, adapted to model
  types. The viewer parser and structural validator are excluded.
- `src/main/java/local/dev/mavenproject7process/Diagram.java`: two-argument
  compatibility adapter to the unified CLI; no rendering or parsing logic.
- `src/main/java/local/dev/mavenproject7process/launchers/GlobalFinancialSystemPdfLauncher.java`:
  migrates the viewer launcher's function using the existing authoritative XML
  and a project-relative output path.
- `src/test/java/local/dev/mavenproject7process/tests/GraphicalChecks.java`:
  JDK-only graphical/API/CLI regression checks.
- `src/test/resources/viewer-geometry.properties`: 29 pre-migration scope geometry
  hashes, not copied knowledge models or a retained second renderer.
- `scripts/verify-pdfs.py`: independent Poppler verification and page rendering.
- This report.

Modified: `Main.java`, the existing `RegressionChecks` test entry point, README,
ARCHITECTURE, BPMN-SUBSET, DESIGN-BASELINE, AI-AUTHORING-GUIDE and PROJECT-STATUS.
The existing test-phase Maven configuration runs both suites; `pom.xml` needs no
new module, dependency or duplicated application configuration.

Removed: no historical source or records. Redundancy is eliminated by omitting the
viewer parser, validation, scaffold main class, POM and copied XML from the unified
application. No original viewer file or Git history was removed or changed. All
eight existing process launchers, reference/financial XML and stored printouts,
historical 1.0 acceptance records and the earlier model-refactoring report remain
unchanged. Current software work does not revise financial knowledge 1.3.

Migration source: `xqvzntrp/processviewer` commit
`b601c82f69ebb6935b2236740db34301a8876296`; original `Diagram.java` SHA-256:
`9d08eb49c51bf180fd604758aa7ceb5591ea00cbe1e068858e913f3a50cb5c02`.
The prior uncommitted viewer compiler-POM fix remains exactly as found. Repository
histories are retained in their original repositories; migration provenance is
recorded here rather than rewriting history or importing another Maven project.

## Command line and NetBeans

Run from the process project root after building:

```sh
# Existing textual stdout behavior
java -cp target/classes local.dev.mavenproject7process.Main model.xml

# PDF only; no stdout business output
java -cp target/classes local.dev.mavenproject7process.Main model.xml --pdf target/model.pdf

# Both files from one parse
java -cp target/classes local.dev.mavenproject7process.Main model.xml --text target/model.txt --pdf target/model.pdf

# Former viewer's two-argument style, adapted to the unified package
java -cp target/classes local.dev.mavenproject7process.Diagram model.xml target/model.pdf
```

With no arguments, the existing Order Intake fallback and stderr notice remain.
The optional flags can be supplied in either order. Existing generated outputs
may be replaced; output parents must already exist. XML/BPMN extensions, aliases
of the input (including existing hard links and symlinks), resolved directory
aliases and colliding output destinations are rejected. Unknown, repeated or
incomplete options fail with stderr diagnostics and nonzero status.

NetBeans **Run File** on existing launchers still produces text. Use the new
`GlobalFinancialSystemPdfLauncher` for `target/global-financial-system.pdf`, or
set Main's Run arguments to the XML path plus output flags. JDK 21 and Maven are
required. The old `processviewer` package/launcher is not shipped; its PDF function
is available under the process package. The nonfunctional scaffold is not retained.

## Verification evidence

Before migration, `mvn clean install` passed all 210 existing textual checks.
The old viewer generated PDFs for all 17 process examples plus its packaged model;
all 18 runs were repeated and were byte-identical. Its packaged PDF also matched
the stored PDF exactly. The 17 process models contained 29 scopes the old viewer
actually rendered; their diagram geometry hashes were captured before migration.

After migration:

| Verification | Result |
|---|---|
| Existing textual checks | 210 passed; all seven reference and ten financial outputs match captured hashes and stored printouts |
| Repeated text/CLI runs and existing launchers | Passed; all eight text launchers unchanged |
| Graphical Maven checks | 2,553 passed: PDF framing/xref offsets, content, page counts, repeated bytes, public API, compatibility adapter, PDF launcher and output safeguards |
| Original diagram geometry | All 29 captured drawing/routing geometries match; this excludes text styling, page translations and added placeholder pages |
| Independent PDF readers/renderers | `pdfinfo`, `pdftotext` and `pdftoppm` opened/extracted/rendered all 17 PDFs / 54 pages |
| Independent content checks | All 2,178 names/IDs, documentation/question/condition blocks and structural-reference checks passed |
| Text bounds/overlap checks | All 30,646 extracted word boxes inside page bounds; no word-box overlaps above the verifier's 25% area threshold |
| Visual inspection | Contact sheets for all pages plus readable-size reviews of cyclic/nested reference diagrams, gateway labels, financial notes and monospaced accounting tables |
| Independent operation | All 18 production sources compiled using `javac --release 21 -classpath ''`; the JDK-only classpath generated the same PDF without viewer sources or artifact |
| Architecture audit | DOM/parser imports occur only in BpmnParser; Main has one parse call supplying both generators; model/parser/text generator unchanged |
| Repository/content preservation | Viewer file fingerprints unchanged; financial/reference examples and historical records unchanged |
| Final build | `mvn clean install`: BUILD SUCCESS, both regression suites executed |

`mvn test` or `mvn clean install` runs the dependency-free Java suites. The exec
runner prints separate text and graphical PASS summaries; no JUnit dependency is
added. For independent reading/rendering verification, run
`python3 scripts/verify-pdfs.py` after building. It requires Python 3 and Poppler,
creates all PDFs/previews under `target/pdf-verification`, and records JSON results.
Those tools are development checks, not application dependencies.

## Deliberate differences and remaining limitations

PDF byte equivalence to the old viewer is not claimed. Diagram geometry is
preserved for the captured scopes, while presentation intentionally changes:
model-normalized documentation removes XML indentation and surrounding blanks;
explicit gateway types/directions and X/+ markers are included; subprocesses get
[+] markers; previously skipped undefined scopes get their own placeholder pages.
There are 54 pages across the new 17 PDFs versus 29 across the old 17 PDFs.
Event/gateway label-ID collisions found during verification were corrected, and
wrapped register headings/IDs fit their columns. Literal `@` content is retained.
Names without meaningful text fall back to stable IDs. The unified parser also
rejects unsupported attributes/cardinalities/lane references the old viewer did
not fully validate. This applies the established process profile consistently.

Inherited limitations remain: Windows-1252 PDF text, Helvetica/Courier without
embedded Unicode fonts, textual lane registers rather than swimlanes, heuristic
wrapping/table formatting, large variable-size pages with continuation layers
rather than A4/Letter pagination, and possible routing/layout failures for graphs
outside the verified examples. Long pages need zoom/fit-to-width. Text-only output
continues to support UTF-8 when PDF encoding rejects a character. Generic
unbounded-depth/size graphs and arbitrary long labels have not been certified.
A word-box test does not prove every aesthetic or line-routing property. No full
BPMN/XSD conformance, economic correctness or all-platform equivalence is claimed.

No known failing migration or regression remains within the stated scope.

## Recommended release and repository archival

Keep `local.dev:mavenproject7process:1.0-SNAPSHOT` during review. After acceptance,
recommend one coordinated **Software 1.1.0** release for the added PDF capability;
knowledge revision stays independent. Review/merge the full branch ancestry,
update the Maven version and release notes together, run verification and tag the
accepted process commit. Do not release or merge the old model branch separately
without accounting for the consolidation branch's ancestry.

Only after acceptance: preserve a backup/all-refs bundle of `processviewer`, add a
final README notice linking the accepted process release and migrated CLI, push
that notice, then archive the old repository through GitHub settings. Keep its
history and archived URL available; do not delete it. Direct future issues,
software development and coordinated releases to `process`. No archival, remote
notice, repository deletion or main-branch merge has been performed in this phase.
