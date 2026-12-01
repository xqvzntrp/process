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

## PDF generation

`PdfGenerator.generate(ProcessModel)` returns deterministic PDF 1.4 bytes without
file I/O or XML interpretation. Each invocation creates a private `Rendering`
object with its own pages, coordinates, navigation destinations and links. The
public generator is stateless: callers can reuse one instance concurrently, and
a failed invocation cannot leave pages in another call. No global mutable
rendering state or synchronized generation lock remains.

There is one arrow-free PDF implementation. Fixed stage columns express
progression, and horizontal lanes express responsibility. Iterative depth-first
traversal excludes back edges only while assigning deterministic longest-path
stages. Every original flow remains represented by FROM/NEXT links and the
transition register, including loops and flows across pages. This is descriptive
ordering, never process execution. No arrow routing, obstacle avoidance or
geometric optimization remains in active source.

Each scope is independent. Containers with members and no flows use collection
directories; subprocess cards link to their own scopes and back to the parent.
Undefined subprocesses have placeholder scope pages. Questions have explicit
navigation and complete registers. Knowledge references retain full names, IDs,
flow endpoints/conditions, gateway directions, lane sets/membership and model
normalized documentation in Courier. Cards can shorten labels; registers preserve
full knowledge. The fixed landscape page is 1190 by 842 points, with eight compact
row slots per lane band. See [PDF-DESIGN.md](PDF-DESIGN.md).

Standard font metrics avoid installed fonts, AWT and display-server dependencies.
Unsupported Windows-1252 code points become explicit `[U+XXXX]` notation before
wrapping; supplementary code points and fallback tokens stay intact. Native
Unicode fonts, exhaustive typography/card clipping verification, and BPMN DI are
outside this alpha. The 18 example PDFs retain the exact bytes of the accepted
alpha.1 guided output. Its engineering-alpha page banner is retained as part of
that rendering baseline.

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

`mvn test` runs `RegressionChecks` through the test-phase Maven exec goal and then
`GraphicalChecks`. `mvn clean install` includes both suites; `-DskipTests` skips
them. There are no JUnit or application dependencies.

`baseline.properties` keeps all 18 XML/text hashes: the 17 original pre-refactor
examples and the engineering example captured at alpha.1. Parser, model, textual
generator, vocabulary, examples and stored printouts are unchanged by alpha.2.
Knowledge changes require explicit review before updating a baseline entry.

`pdf-baseline.properties` freezes the accepted alpha.1 guided PDFs from commit
`a0ab38f`, independently of the new renderer. Checks cover byte equivalence,
semantic content, PDF object offsets, valid page destinations, rectangular-only
drawing paths, sequential/concurrent API reuse, Unicode fallback and CLI/source
protection. Historical 29-diagram geometry tests are available in Git history,
not in the active suite. Inspect PDFs for readability in addition to automation.

The current development artifact is `local.dev:mavenproject7process:2.1.0-alpha.2`.
See [RELEASE-2.1.0-alpha.2.md](RELEASE-2.1.0-alpha.2.md) for the consolidation and
verification record. Tag `v2.0.0` preserves the historical accepted unified
application; its tests were rerun before retiring the legacy renderer.
Historical acceptance files and earlier reports remain records of their own
versions. Pushing, tagging and publishing a release are separate actions.
