# Process design baseline

## Current architecture — 2.1.0-alpha.2

One parser, one immutable semantic model, and two complementary representations:
permanent text and one arrow-free PDF. The user accepted the guided renderer as
the permanent replacement for the old graphical layout. Simplicity is an explicit
architectural decision. Remove obsolete implementations from active source;
preserve their evidence in Git history.

- Position communicates progression; swimlanes communicate responsibility.
- FROM/NEXT links communicate every original relationship, including loops.
- Subprocess navigation communicates hierarchy; collection directories group
  independent members without inventing sequence flows.
- Documentation preserves knowledge and open questions expose uncertainty.
- No arrows, routing engine, obstacle avoidance or geometric optimization.
- Each PDF generation owns its rendering state. Keep the standard public API,
  CLI and PDF launcher; do not add a parallel rendering subsystem.

The authoritative XML, model, parser, frozen vocabulary, textual output, examples
and semantic IDs are unchanged. Keep dependency-free Java 21. The acceptance
criteria are semantic fidelity, deterministic bytes, clickable navigation,
source-file protection and the existing public API/CLI. See
[ARCHITECTURE.md](ARCHITECTURE.md), [PDF-DESIGN.md](PDF-DESIGN.md) and
[RELEASE-2.1.0-alpha.2.md](RELEASE-2.1.0-alpha.2.md).

## Historical Version 1 design

The sections below preserve the original design and its deferred browser-viewer
idea as historical context. Current rendering responsibilities are specified
above; the former browser proposal and legacy graphical layout are superseded.

## Purpose
Support human and AI collaboration in understanding business processes, not execution. AI is the primary model author. Demonstrate usefulness through a deterministic textual representation before graphical work. The source BPMN is authoritative; never invent or silently discard knowledge.

## Artifact
Valid BPMN 2.0 XML, one root process, non-executable, semantic-only (no layout required). Support nested embedded subprocesses, including undefined subprocesses; start/end events and lane assignments are optional. Standard documentation and natural-language conditions are descriptive, never evaluated. Open questions are optional text-only `question` elements in namespace `urn:process-understanding:open-questions`, inside BPMN `extensionElements`. Remove questions once answered and incorporate established knowledge into the model. No question lifecycle metadata.

## Vocabulary
Java enums define the supported subset: definitions, process, startEvent, endEvent, task, subProcess, exclusiveGateway, parallelGateway, sequenceFlow, laneSet, lane, flowNodeRef, documentation, conditionExpression, extensionElements. Custom vocabulary is separate. Identify elements by namespace and local name. Branching, merging, parallelism and cycles are represented using ordinary flows. Lane assignments are scope-specific, with no inferred inheritance. Flows and lane references must resolve within their own scope. Undefined means no internal flow nodes; defined does not imply complete.

## Version 1
Dependency-free Java command-line application using the JDK. Read a local XML file, interpret and check the supported subset, produce a structured System.out printout. No HTML, JavaScript, layout or viewer implementation. Maintain this printout as a permanent capability. No execution, simulation, decision engine, automatic business analysis, external references or question management.

## Output
Reference pairs illustrate the desired output. Preserve authored order within categories; print root then subprocess sections depth-first. Include names and IDs in paths and flow endpoints, flow IDs and labels, lane names and IDs, documentation, conditions, open questions, subprocess state. Display concise standard gateway semantic explanations separately from authored knowledge. Omit absent optional information. Subprocess documentation and questions may repeat in parent and own sections to support independent reading. Enumerate nodes and edges rather than execution paths. Never infer business knowledge. Keep validation diagnostics separate from business output.

## Validation
Reject malformed XML, duplicate IDs and invalid scoped references; explicitly report unsupported BPMN elements. Missing business knowledge is not a structural error. Official schema validation is distinct from subset validation. The release profile is documented in BPMN-SUBSET.md. Official XSD conformance remains unverified. Reference XML files have been checked for well-formedness, unique IDs and scoped flow/lane references, not official XSD conformance.

## Future direction (deferred)
Java generates one reusable standalone HTML viewer that loads independent local BPMN XML files offline. No third-party libraries or runtime Java/server. Generated vocabulary comes from Java enums; browser-native JavaScript handles XML interpretation, deterministic automatic layout and SVG rendering. Left-to-right orientation, optional horizontal swimlanes, subprocess drill-down and breadcrumb navigation, documentation and open questions. Source XML unchanged. Avoid duplicating implementations unnecessarily; settle shared semantics only when viewer work is authorized.

## Development discipline
Implement only agreed current requirements. Identify proposed improvements separately and obtain approval before scope expansion. Use reference examples to drive the implementation, not the reverse. Evaluate whether a human or AI can understand the model from the printout alone before moving on. Do not assume a committed roadmap beyond Version 1.

## Release freeze
The 15 standard elements and one custom question element are frozen for 1.0. Prefer rich standard documentation over vocabulary expansion. Preserve authored paragraphs, line breaks and relative indentation in documentation. The viewer is excluded from this release.
