# PDF design contract

The PDF is a navigable knowledge document. It is the application's only graphical
representation, implemented by `PdfGenerator`. The source BPMN is authoritative.

- Preserve the immutable model, original parser, textual generator and vocabulary.
  Use Java 21 with no runtime dependencies.
- Each scope is independent. Containers with members and no sequence flows use
  a collection directory. Undefined subprocesses remain explicit.
- Stage assignment is deterministic: exclude DFS back edges only for ranking,
  then assign longest-path stages. Preserve every original flow in the document.
- Fixed columns express progression, and fixed horizontal swimlanes express
  responsibility. Nodes sharing a lane/stage use separate slots. Preserve lane
  ordering across page bands.
- Use no direct arrows or routing engine. Clickable FROM/NEXT references show
  immediate predecessors/successors, including loops and links across pages.
  Overflow leads to the complete transition register, which preserves flow IDs,
  endpoints, labels and absent/empty/nonempty conditions.
- Cards show human-readable types. Full names and semantic details remain in
  knowledge references. Questions and subprocesses have explicit navigation.
- Prefer fixed pagination over geometric optimization. Whitespace is acceptable.
  Use 80-point row slots, 70-point cards and eight row slots per page.
- Preserve all documentation blocks and relative spacing. Unsupported Unicode
  uses explicit notation before width measurement; native Unicode is not provided.
- Use private per-generation state, deterministic serialization and standard
  font metrics. Keep file writes and source protection in the CLI adapters.

Current alpha limits: exhaustive visual/card clipping verification is outstanding,
long card labels can shorten, and fallback notation is not native Unicode.
The regression suite verifies all 18 models, semantic content, byte equivalence
to alpha.1, navigation, concurrent API calls and source-file protection. Inspect
rendered pages as well as running automated tests.
