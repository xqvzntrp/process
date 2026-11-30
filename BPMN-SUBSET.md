# Supported XML profile — 1.0

This is a restricted descriptive profile, not a complete BPMN implementation or XSD validator. Standard namespace: `http://www.omg.org/spec/BPMN/20100524/MODEL`. Extension namespace: `urn:process-understanding:open-questions`. Prefixes may vary. Java enums define the frozen vocabulary. Only the following elements and unqualified attributes are accepted (namespace declarations are permitted).

| Element | Allowed attributes | Allowed direct children |
|---|---|---|
| definitions | id, targetNamespace | process (exactly one) |
| process | id, name, isExecutable | documentation, extensionElements, laneSet, flow nodes, sequenceFlow |
| subProcess | id, name | same children as process |
| task, startEvent, endEvent | id, name | documentation, extensionElements |
| exclusiveGateway, parallelGateway | id, name, gatewayDirection | documentation, extensionElements |
| sequenceFlow | id, name, sourceRef, targetRef | documentation, extensionElements, conditionExpression |
| laneSet | id | lane |
| lane | id, name | flowNodeRef |
| documentation, conditionExpression, flowNodeRef | none | text only |
| extensionElements | none | oq:question |
| oq:question | none | text only |

Flow nodes are task, subProcess, startEvent, endEvent, exclusiveGateway and parallelGateway. IDs are required on process, laneSet, lane, flow nodes and sequenceFlow; optional on definitions. All supplied IDs must be globally unique and match `[A-Za-z_][A-Za-z0-9._-]*` (a deliberately restricted ASCII NCName profile). targetNamespace is required and nonblank. References are unprefixed IDs within the immediate scope. A node can have at most one lane assignment; lanes are not inherited. At most one extensionElements per element and one conditionExpression per flow. Names, documentation, questions, start/end events and lane assignment are optional. A subprocess with no immediate flow nodes is undefined. isExecutable must be absent, false or 0. gatewayDirection is Unspecified (default), Diverging, Converging or Mixed. Conditions are text, never evaluated. Use standard BPMN XML child ordering: documentation, extensionElements, laneSet then flow elements; for sequenceFlow place conditionExpression after documentation and extensionElements.

No DI, pools, specialized events, call activities, default-flow attributes, incoming/outgoing elements, external references or other extensions are supported. Unsupported constructs are rejected. The profile checks are not exhaustive standard schema or execution-semantic checks; authors must also comply with BPMN 2.0. Official XSD validation was not completed because the schema download was unavailable in the release environment.

Documentation preserves lines, paragraphs, relative indentation and interior spacing; leading/trailing blank lines and common indentation are removed. Multiple documentation blocks are separated by a blank line. Use a consistently indented multiline block for tables. Conditions and questions normalize whitespace; element-level questions retain 48-character wrapping. Output is UTF-8 and uses LF. Diagnostics go to stderr with nonzero exit status; no partial business output on validation failures.

## Architectural implementation

The profile above is unchanged by the BPMN-aligned refactoring. `BpmnParser`
validates XML and constructs the immutable `ProcessModel`; container constructors
check immediate flow/lane references, and complete model construction checks
global identifiers and unique containment. `TextualGenerator` and `PdfGenerator` consume only the
model. PDF encoding/layout restrictions do not change the accepted XML profile. See [ARCHITECTURE.md](ARCHITECTURE.md) for the type hierarchy, invariants,
intentional BPMN deviations and public Java API. Acceptance remains a profile
check, not official XSD or complete BPMN semantic validation.
