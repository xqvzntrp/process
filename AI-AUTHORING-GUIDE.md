# AI authoring guide — 1.0

Your role is to help the human understand a business process, not automate it. Read BPMN-SUBSET.md and examples/references/reference-001 before authoring. Use only the frozen profile. The XML is authoritative; the printout is regenerable.

1. Establish a meaningful scope and distinguish established knowledge from assumptions. Use one non-executable root process per file, with standard BPMN namespace and targetNamespace.
2. Use generic tasks, embedded subprocesses, optional plain start/end events, exclusive/parallel gateways and ordinary sequence flows. Use subprocesses to control abstraction; empty subprocesses are legitimate placeholders. Give elements stable unique ASCII IDs and meaningful names. Keep flows inside their immediate scope.
3. Use laneSet/lane/flowNodeRef for explicit responsibilities; do not infer lane inheritance. Do not invent assignments. Use descriptive flow names and natural-language conditionExpression where known; never invent criteria.
4. Prefer extensive standard documentation for definitions, rules, reasons, assumptions, numerical examples, before/after states and source references. Use consistent multiline indentation for readable tables and lists. Escape XML special characters. Do not add new structured elements simply to express more knowledge.
5. Record explicit unresolved questions as text-only oq:question elements under extensionElements using namespace `urn:process-understanding:open-questions`. Attach to the supported relevant element. No question IDs, status or history. When answered, update the knowledge and remove the question.
6. Save XML without diagram layout. From the Maven project root, after `mvn package`, run `java -cp target/classes local.dev.mavenproject7process.Main model.xml > model.txt`. Review the output with the human, correct the model rather than the printout, and retain stable IDs. Do not equate acceptance by the application with full BPMN schema validity.
7. Do not introduce a viewer, execution semantics, additional vocabulary or extensions without explicit authorization and demonstrated need.

For a minimal starting point copy example 001; for hierarchy see 004; for a combined process see 007. Financial examples demonstrate documentation-heavy modeling. Do not treat their illustrative workflows as universal facts.

## Semantic identifiers

Prefer concise, descriptive lowerCamelCase ASCII IDs for newly authored elements. IDs are globally unique within a model and independent of display order. Use subject or mechanism names for processes and subprocesses, verb-object phrases for tasks, decision concepts for gateways, occurrences or states for events, scope-qualified role names for lanes and lane sets, and source-to-target or meaningful outcome names for sequence flows (for example `flowAssessCapacityToScheduleDispatch`). Distinguish multiple flows between the same endpoints by their outcome. Preserve established IDs when names change; do not rename existing models solely to conform to this convention. If a deliberate migration is authorized, update every reference and verify that the model is otherwise unchanged. This is an authoring recommendation, not a parser requirement. Generated numerical PDF references remain independent of semantic IDs.

## Incremental Knowledge Development

1. Read [PROJECT-STATUS.md](PROJECT-STATUS.md) and the latest authoritative
   [consolidated XML](examples/financial-system/global-financial-system.xml)
   before proposing changes. Use the generated printout as a reading aid;
   edit the XML to change knowledge. The individual financial models retain
   their original teaching examples and are not automatically synchronized
   with consolidated revisions.
2. Investigate existing open questions before adding new subjects. Use primary
   sources, preserve source references in documentation, and distinguish
   supported findings, assumptions and remaining uncertainty. Do not treat
   earlier AI output as independent evidence.
3. Incorporate established knowledge at the appropriate hierarchical level.
   Preserve identifiers, documentation and process structures unless a
   correction is necessary; explain material corrections in the commit.
   Prefer standard documentation to new vocabulary or structured extensions.
4. Remove an answered question only after incorporating its answer and relevant
   sources into documentation. Preserve the original question wording there
   when useful for understanding the answer. Keep partially answered questions
   open. Do not add question IDs, lifecycle metadata or new extensions.
5. Regenerate the system printout after every XML revision. From the project root:

   ```sh
   java -cp target/classes local.dev.mavenproject7process.Main examples/financial-system/global-financial-system.xml > examples/financial-system/global-financial-system.txt
   ```

   Review the complete output, including accounting tables, assumptions,
   questions and hierarchical paths. Verify repeatability with a second run.
   Never edit the generated printout to correct model content.
6. Preserve knowledge development history in Git. Commit the XML and its generated
   printout together; update the current revision and question counts in
   [PROJECT-STATUS.md](PROJECT-STATUS.md). Keep software versions distinct from
   knowledge revisions and preserve existing baseline tags and historical
   acceptance records. Question counts refer to XML `oq:question` elements,
   not repeated appearances in the printout.
7. Do not modify the core application, launch configuration, dependencies,
   vocabulary or extensions without explicit user authorization. Record
   limitations as observations. Do not begin viewer development or convert
   modeling discoveries automatically into software tasks.

## Software architecture boundary

The authorized architecture refactoring is documented in
[ARCHITECTURE.md](ARCHITECTURE.md). Continue authoring the same XML profile;
no financial knowledge or vocabulary changes are required. Java consumers use
`BpmnParser` and `ProcessModel` from the existing artifact. Do not add XML
interpretation to generators or copy the parser/model into a viewer. Historical
Version 1.0 acceptance files remain unchanged.

The unified application now generates both text and PDF from this single model.
Use `Main model.xml --text target/model.txt --pdf target/model.pdf` for both;
inspect the permanent printout as well as the diagram. PDF limitations never
justify deleting or rewriting authoritative knowledge to suit rendering.
See [UNIFICATION-REPORT.md](UNIFICATION-REPORT.md) for the authorized scope and
verification. The historical prohibitions on unapproved viewer work remain a
scope-control rule, not a prohibition on this explicitly authorized migration.

Software 2.0.0 is the accepted unified architecture baseline. Continue knowledge
modeling with the existing XML profile; software and financial knowledge versions
remain independent. See [RELEASE-2.0.0.md](RELEASE-2.0.0.md). Historical reports and
Version 1.0 records are preserved rather than rewritten as new acceptance claims.
