> Historical alpha.1 record. The guided renderer became the sole `PdfGenerator`
> in 2.1.0-alpha.2. Use the [current design](PDF-DESIGN.md), standard `Main --pdf`
> CLI and [alpha.2 release notes](RELEASE-2.1.0-alpha.2.md). Commands and validation
> counts below describe earlier builds; they are not current verification claims.

# Guided PDF design contract

The guided PDF is a navigable knowledge document, not a conventional BPMN drawing.

- Preserve the immutable semantic model and original parser. No new dependencies.
- Each scope is independent; collections without flows use a directory.
- Stage assignment is deterministic: exclude DFS back edges only for ranking, then assign longest-path stages. Preserve every original flow.
- Fixed columns represent stages; fixed horizontal lanes represent responsibility. Multiple nodes in a lane/stage use separate slots. Preserve lane ordering across pages.
- **No direct arrows or routing engine.** FROM and NEXT references are the uniform representation of immediate predecessors and successors, including loops and cross-page links. Overflow links lead to the complete transition register. Conditions and distinct flow identifiers remain in that register.
- Standard cards use human-readable element types. Full names and semantic details remain in registers.
- Questions and subprocesses use explicit internal navigation.
- Fixed pagination is preferred over geometric optimization. Whitespace is acceptable.
- Keep the legacy renderer unchanged. Verify all example models and regression tests before release.

Current limitations: full text fidelity and visual coverage remain unverified; WinAnsi fallback is explicit Unicode notation, not native Unicode. Reference overflow requires consulting the register. This is an engineering build, not a release.

- Compact fixed grid: 80 pt row slots, 70 pt cards, eight row slots per page.
