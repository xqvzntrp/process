# BPMN-aligned architectural refactoring report

Recorded 2026-11-30. Repository: `git@github.com:xqvzntrp/process.git`, working copy
`/home/alex/NetBeansProjects/mavenproject7process`. Branch:
`refactor/bpmn-process-model`. Starting HEAD:
`84a91b999eef4f6bf9a3d99c51242d474dfad04e`. No merge or push was performed.
The earlier compiler-plugin fix was already uncommitted at the start and is
retained in this branch. Maven coordinates stay
`local.dev:mavenproject7process:1.0-SNAPSHOT`, with Java 21.

## Previous and revised architecture

This checkout had no `ProcessModel.java`. `Main.java` performed secure DOM loading,
XML-profile validation, scoped-reference validation, knowledge normalization and
recursive textual rendering. DOM elements were the application model; the text
printer also checked structural references. Temporary node/lane maps were rebuilt
while printing. There was no separate reusable domain model or parser API.

The revised pipeline is BPMN XML → `BpmnParser` → `ProcessModel` →
`TextualGenerator`. `Main` is a CLI adapter. Parsing validates the supported XML
profile and resolves references; model construction enforces structural invariants;
the generator only formats validated conceptual objects. DOM and resolution maps
are temporary parser details. Existing CLI defaults, launchers and UTF-8/LF output
are retained. Malformed XML reports one application error rather than an additional
default SAX diagnostic. The parser itself never prints or exits.

## Decisions and BPMN alignment

- Implement the requested hierarchy as public nested types in one model source
  file. A root `Process` is a container, not a `FlowNode`. `SubProcess` is an
  `Activity` and a `FlowElementsContainer`. The shared interface avoids forcing
  roots and embedded activities into the same class hierarchy.
- Retain `LaneSet` because its grouping and globally unique IDs are already part
  of the supported vocabulary. Two gateway and two event kinds use enums rather
  than additional subclasses. Reuse all four existing gateway directions.
- Use final immutable objects, sealed types and copied lists. Child-first
  construction prevents containment cycles; complete-model duplicate-ID checks
  reject shared containment. No mutable parent links or framework are necessary.
- Preserve one authored flow-element list per scope; derive node/flow lists.
  Flow endpoints and lane membership use actual node references with identity
  checks. Root endpoints are excluded by type. Cross-scope references are rejected;
  sequence-flow cycles remain possible. XML order is presentation order, while
  directed sequence flows preserve the BPMN ordering relation.
- Keep documentation blocks and descriptive questions on the common base.
  Normalize XML indentation/whitespace once in the parser. Retain an optional
  condition value so empty and absent conditions remain distinguishable.
- The model has no serialization/presentation dependencies. Public constructors
  support non-XML callers; a global ID index refers to the same immutable objects.
  Existing XML vocabulary/direction enums remain reusable outside parser code.

The hierarchy/container/endpoint choices align with the
[OMG BPMN 2.0.2 specification](https://www.omg.org/spec/BPMN/2.0.2/) and
[normative metamodel](https://www.omg.org/spec/BPMN/20100501/BPMN20.cmof).
Intentional simplifications include omitting unused intermediate BPMN types,
putting shared names/knowledge in `BaseElement`, and supporting only the frozen
profile. Open questions remain a deliberate knowledge extension. Single-root,
ASCII-ID and single-lane rules are profile restrictions. No execution, additional
vocabulary, rendering, DI, pools or message flows were added. Full XSD and BPMN
conformance remain unverified; existing permissive connection/child-order checks
were not silently strengthened into a complete BPMN validator.

## File inventory

Created:

- `src/main/java/local/dev/mavenproject7process/ProcessModel.java` — conceptual
  hierarchy, immutable containment, scoped checks and global ID lookup.
- `src/main/java/local/dev/mavenproject7process/BpmnParser.java` — single XML
  interpretation implementation, profile validation and model construction.
- `src/main/java/local/dev/mavenproject7process/TextualGenerator.java` — model-only
  deterministic permanent printout.
- `src/test/java/local/dev/mavenproject7process/tests/RegressionChecks.java` —
  dependency-free regression runner from a separate consumer package.
- `src/test/resources/baseline.properties` — SHA-256 XML/output evidence for all
  17 models, captured before refactoring.
- `ARCHITECTURE.md` and this report — current API, responsibilities, invariants,
  rationale, verification and viewer integration guidance.

Modified:

- `Main.java` — delegates to parser/model/generator, retaining the CLI contract.
- `pom.xml` — retains the compiler 3.13.0 fix and binds the existing Maven exec
  plugin 3.1.0 to run regression checks in the test phase. No application or test
  library dependency was introduced.
- `README.md`, `DESIGN-BASELINE.md`, `BPMN-SUBSET.md`, `AI-AUTHORING-GUIDE.md`,
  `PROJECT-STATUS.md` — describe the authorized architecture while distinguishing
  current software work from the frozen historical release and knowledge status.

Removed: none. Existing vocabulary enums, launchers, all financial/reference XML
and printouts, `VERSION-1.0-BASELINE.txt`, `RELEASE-TESTS.txt`, baseline Git tag and
historical commits remain unchanged. No `processviewer` or third repository work.

## Verification evidence

Before editing source, all seven reference and ten financial XML examples were
run through the old application; all outputs matched their stored printouts.
XML/output SHA-256 values were captured independently in the test manifest.
After refactoring, all 17 generated outputs matched those hashes and stored
printouts byte-for-byte. XML hashes remained unchanged. Re-parsing and repeated
generation of each model produced identical output.

The Maven test-phase runner passed 210 checks, including:

- All 17 XML/output baselines and repeated parsing/generation and independent CLI executions.
- Thirty invalid XML cases: malformed XML, forbidden DOCTYPE, duplicate/missing/
  invalid IDs (including nested and metadata collisions), unsupported namespaces/
  vocabulary/attributes/children, unexpected text, invalid flow and lane references,
  root endpoints, parent/child/sibling scope crossings, duplicate assignments,
  conditions/extensions, gateway directions, executable roots, missing namespace
  metadata and zero/multiple roots.
- A synthetic model with nested and undefined subprocesses, explicit lanes in
  separate scopes, flow-before-node authored order, both event/gateway kinds,
  every direction, sequence cycles/self-loops, conditions and questions.
- Multiple/empty documentation blocks, paragraphs, relative indentation and
  double spaces; normalized questions/conditions; absent versus empty conditions.
- Public API construction without XML, typed endpoint identity, defensive copies,
  immutable lists, global uniqueness and rejection of shared containment. Sealed,
  immutable construction excludes containment-cycle mutation by design.
- CLI explicit/default inputs, fallback notification, missing file/argument errors,
  malformed/nested invalid inputs with no partial business output, and all eight
  unchanged launchers compared with their printouts.

`mvn clean install` completes successfully on Java 21 with the regression runner
in the test phase. The installed JAR is also checked from a standalone Java
consumer and with `jdeps`; application dependencies remain JDK-only (`java.base`
and `java.xml`). Regression checks use explicit failures, not disabled-by-default
Java assertions. Maven Surefire has no JUnit tests; the test-phase exec goal is the
runner and prints its own PASS summary. `-DskipTests` skips the runner.

## Limits and recommended next steps

No known failing regression remains in the verified scope. Byte equivalence is
established for the 17 supplied examples, not every possible XML document.
For multiply-invalid documents the first diagnostic may differ after validation
moved earlier. Extremely deep models still use recursive parsing, indexing and
printing; no unbounded-depth guarantee or resource limit was added. No official
XSD validation, complete BPMN semantic validation or economic-content validation
was performed. Financial knowledge revision remains 1.3.

Review the dedicated branch before merging. Then, in a separately authorized
`processviewer` change, depend on the installed Maven artifact, parse once with
`BpmnParser`, and traverse `ProcessModel` directly. Keep viewer state and layout
outside the model. Add consumer regression tests for subprocess drill-down, scoped
lanes and cyclic graphs. Do not copy the parser/model or create a third repository.
A browser-only deployment would need an explicit interchange/deployment design to
reuse Java interpretation rather than silently adding another parser. Set a
reviewed release/versioning policy before broader API adoption; `1.0-SNAPSHOT`
remains mutable during this phase.
