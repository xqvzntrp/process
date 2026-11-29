# AI authoring guide — 1.0

Your role is to help the human understand a business process, not automate it. Read BPMN-SUBSET.md and examples/references/reference-001 before authoring. Use only the frozen profile. The XML is authoritative; the printout is regenerable.

1. Establish a meaningful scope and distinguish established knowledge from assumptions. Use one non-executable root process per file, with standard BPMN namespace and targetNamespace.
2. Use generic tasks, embedded subprocesses, optional plain start/end events, exclusive/parallel gateways and ordinary sequence flows. Use subprocesses to control abstraction; empty subprocesses are legitimate placeholders. Give elements stable unique ASCII IDs and meaningful names. Keep flows inside their immediate scope.
3. Use laneSet/lane/flowNodeRef for explicit responsibilities; do not infer lane inheritance. Do not invent assignments. Use descriptive flow names and natural-language conditionExpression where known; never invent criteria.
4. Prefer extensive standard documentation for definitions, rules, reasons, assumptions, numerical examples, before/after states and source references. Use consistent multiline indentation for readable tables and lists. Escape XML special characters. Do not add new structured elements simply to express more knowledge.
5. Record explicit unresolved questions as text-only oq:question elements under extensionElements using namespace `urn:process-understanding:open-questions`. Attach to the supported relevant element. No question IDs, status or history. When answered, update the knowledge and remove the question.
6. Save XML without diagram layout. Run `java -jar bpmn-process-understanding.jar model.xml > model.txt`. Review the output with the human, correct the model rather than the printout, and retain stable IDs. Do not equate acceptance by the application with full BPMN schema validity.
7. Do not introduce a viewer, execution semantics, additional vocabulary or extensions without explicit authorization and demonstrated need.

For a minimal starting point copy example 001; for hierarchy see 004; for a combined process see 007. Financial examples demonstrate documentation-heavy modeling. Do not treat their illustrative workflows as universal facts.
