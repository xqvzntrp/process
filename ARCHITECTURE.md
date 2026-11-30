# Process architecture

BPMN XML → `BpmnParser` → `ProcessModel` → `TextualGenerator` / `PdfGenerator`

XML remains the authoritative persistent knowledge. The dependency-free Java 21
model holds descriptive structure and knowledge; it has no DOM, file I/O,
presentation, AI or execution API. `Main` handles arguments, output paths, UTF-8
stdout and diagnostics. Existing launchers still delegate to `Main`. One Maven
project and artifact provide both representations.

## Conceptual model

Public types are nested in `ProcessModel` in package
`local.dev.mavenproject7process`:

```text
BaseElement
├── Process implements FlowElementsContainer
├── LaneSet
├── Lane
└── FlowElement
    ├── SequenceFlow
    └── FlowNode
        ├── Activity
        │   ├── Task
        │   └── SubProcess implements FlowElementsContainer
        ├── Gateway (EXCLUSIVE / PARALLEL)
        └── Event (START / END)
```

`Process` is a root container, not a flow node. An embedded `SubProcess` is both an
activity in its parent's scope and a container of its own flow elements. A
subprocess with no immediate flow nodes remains undefined; defined does not imply
complete. `LaneSet` retains existing grouping and IDs without flattening away
supported knowledge. Lightweight enums avoid additional gateway/event subclasses.
The existing `BpmnGatewayDirection` supplies the four supported directions.
Intermediate BPMN types such as `RootElement` and `CallableElement` are omitted.
The shared base stores names for simplicity, although BPMN declares names on
several specialized types.

Each container stores one ordered `flowElements()` list and ordered `laneSets()`.
`flowNodes()`, `sequenceFlows()` and `lanes()` are derived read-only views.
Sequence flows refer directly to source/target nodes; lanes refer directly to
member nodes. A global ID lookup indexes the same objects, not another model.
There are no retained DOM objects, duplicate graph DTOs or cached adjacency lists.

## Invariants and construction

- IDs use the existing ASCII NCName profile. `ProcessModel` construction checks
  global uniqueness, including definitions, lane sets, lanes and flow elements.
- Public concrete constructors copy collections and reject null values. Types are
  sealed, concrete classes are final, and state is immutable. Construct children
  before containers. There is no mutation operation that can create a containment
  cycle. Reusing a contained element in a second location is rejected when the
  complete `ProcessModel` checks duplicate IDs.
- Container constructors check flow endpoints and lane membership by object
  identity against immediate nodes. At most one lane assignment is permitted per
  node in a scope, with no inheritance. Merely sharing an ID is insufficient.
- `SequenceFlow` accepts only `FlowNode` endpoints: roots cannot be endpoints;
  embedded subprocesses can. Cross-scope edges are rejected. Sequence cycles and
  self-loops are allowed; flow references are not containment children.
- Sequence flows express directed BPMN ordering relations. XML/list order is kept
  for deterministic presentation, not interpreted as execution order. No traversal
  enumerates execution paths, evaluates conditions or runs gateway synchronization.
- Documentation is an ordered list of blocks. The parser removes surrounding blank
  lines and common indentation, preserving paragraphs and interior spacing.
  Questions and conditions normalize XML whitespace. `Optional<String>` preserves
  the distinction between an absent condition and an authored empty condition.
  Programmatic callers supply normalized descriptive text (LF documentation).

Standalone nodes/containers are construction parts; use a complete `ProcessModel`
to establish global validity. `element(id)` returns an optional global lookup.
Empty string denotes an absent name or definitions ID; list order is meaningful.

## Public API and responsibilities

```java
var model = new BpmnParser().parse(java.nio.file.Path.of("model.xml"));
ProcessModel.Process root = model.process();
for (var node : root.flowNodes()) {
    // Inspect node.id(), name(), documentation(), openQuestions(), and concrete type.
}
String printout = new TextualGenerator().generate(model);
byte[] pdf = new PdfGenerator().generate(model);
```

Public constructors also allow building a model without XML. No builder, visitor,
framework or external dependency is required. `BpmnParser.parse(Path)` is the only
XML interpretation entry point. It checks the namespace/attribute/child profile,
identifiers and non-executable root, then resolves scoped references while
constructing the model. Temporary DOM and node maps are discarded. Parser calls
throw `IOException`, `SAXException`, `ParserConfigurationException` or
`IllegalArgumentException`; they do not print or exit. DOCTYPE and external XML
access remain disabled. `Main` reports failures on stderr with nonzero status and
prints no business output until parsing/model validation succeeds. Malformed XML
now produces one application diagnostic rather than an extra default SAX message.
For multiply-invalid documents the first reported error is not a compatibility API.

`TextualGenerator.generate(ProcessModel)` interprets no XML. It preserves the
historical category ordering and depth-first subprocess sections, labels,
documentation, gateway explanations and question wrapping. Generated text is a
permanent reading representation, never the authoritative model.

## BPMN alignment and intentional limits

The root/container distinction, activity/subprocess inheritance and typed
sequence-flow endpoints follow the
[OMG BPMN 2.0.2 metamodel](https://www.omg.org/spec/BPMN/20100501/BPMN20.cmof).
The [specification](https://www.omg.org/spec/BPMN/2.0.2/PDF), particularly clauses
8.3, 8.4.13, 8.4.14 and 10, supplies the terminology and ordering meaning.
This is a compact descriptive profile, not the complete BPMN metamodel.

The vocabulary remains exactly that in `BPMN-SUBSET.md`: no DI, participants,
message flows, specialized activities/events, execution or simulation. The
text-only open-question extension intentionally represents uncertainty. One root,
ASCII IDs and one lane per node are profile restrictions. Existing XML conventions
remain accepted, including empty subprocesses and optional events/assignments.
Validation does not exhaust BPMN connection rules, gateway/condition rules or
schema child ordering. Full XSD or BPMN conformance is not claimed.

## Graphical generation

`PdfGenerator.generate(ProcessModel)` returns deterministic PDF 1.4 bytes, without
file I/O or XML interpretation. Private per-call rendering state holds layout,
page sizes, drawing commands and serialization. The migrated layered layout,
cycle fallback and obstacle-aware orthogonal routing use only scoped model nodes
and edges. Layout is a derived view, never stored on the conceptual model.
Renderer reuse cannot retain another model's pages. Embedded standard font
metrics avoid installed-font, AWT or display-server dependencies.

The PDF includes diagrams plus question, documentation, lane and flow registers.
The flow register carries IDs, endpoints, authored labels and conditions. Gateway
markers/types/directions and subprocess markers are explicit; empty subprocesses
receive placeholder pages. Documentation uses model-normalized blocks, retaining
relative indentation and a monospaced heuristic for tables. Structured register
rows keep literal `@` characters separate from headings. Long register rows wrap
and fit within columns. Event IDs are placed below wrapped names; gateway labels
use two compact rows for the existing examples. No business interpretation occurs.

Inherited limits include Windows-1252 text, variable-size pages with continuation
layers rather than paper-size pagination, textual lane membership, heuristic label
layout and potential routing failures for untested graphs. Full typography and
BPMN DI fidelity are outside this renderer. The CLI preserves UTF-8 textual output
when PDF characters are unsupported.

## CLI and output ownership

`Main model.xml` preserves textual stdout. `--text output.txt` and/or
`--pdf output.pdf` choose files and parse XML once. Unknown/duplicate/missing
options fail before generation. All requested representations finish before file
writes. XML/BPMN extensions, aliases of the source and colliding destinations are
rejected, including resolved directory aliases and existing hard links. Parent
directories must exist. Each file is written through a sibling temporary file and
replaced atomically where supported. The pair is not a filesystem transaction: a
later I/O failure can leave one output updated. Generation/validation errors do
not change either output. Callers using the byte-array API own file safety.

`Diagram` is a two-argument compatibility adapter to `Main`, not another renderer
or parser. `GlobalFinancialSystemPdfLauncher` replaces the old viewer launcher's
function without hard-coded machine paths; all eight text launchers are unchanged.

## Verification and release


`mvn test` runs `RegressionChecks` through a test-phase Maven exec goal; there are
no JUnit or application dependencies. `mvn clean install` runs it as well. Standard
`-DskipTests` skips it. The SHA-256 manifest records XML and pre-refactor output for
all 17 examples, independently of stored printouts. Intentional future knowledge
changes require reviewing new XML/printouts and updating the affected manifest
entry; never update it just to hide a regression. See `REFACTORING-REPORT.md` for
recorded results and limits. Historical 1.0 acceptance files are unchanged.

`GraphicalChecks` extends the same test phase with PDF structure/content checks,
29 frozen pre-migration diagram geometry hashes, repeated bytes and CLI safeguards.
`scripts/verify-pdfs.py` independently uses Poppler to open/render every PDF and
check extracted knowledge and word bounds/overlaps. See
[UNIFICATION-REPORT.md](UNIFICATION-REPORT.md) for current evidence, deliberate
behavioral changes and remaining limitations.

The accepted coordinated release is **Software 2.0.0**, with Maven coordinates
`local.dev:mavenproject7process:2.0.0`. See [RELEASE-2.0.0.md](RELEASE-2.0.0.md).
The old viewer artifact is not a dependency. Both source and repository histories
are preserved; viewer files remain untouched. Archiving it, publishing a release
and pushing repository changes remain separate actions. Earlier refactoring
reports retain their review-time version recommendations as historical records;
2.0.0 is the accepted architectural milestone. Further software changes require
explicit scope; knowledge modeling continues against this accepted foundation.
