# Project status

Knowledge status recorded: 2026-11-29; software architecture update: 2026-11-30.
Update this document when knowledge advances;
retain historical software acceptance records unchanged.

## Current state

| Property | State |
|---|---|
| Core software | 2.1.0-alpha.2 — accepted arrow-free PDF design; historical 2.0.0 and Version 1.0 preserved |
| Maven artifact version | `2.1.0-alpha.2` |
| Financial knowledge revision | 1.3 |
| Knowledge baseline tag | `financial-knowledge-v1.0` |
| Latest knowledge commit | Revision 1.3; resolve with `git log -1 --format=%H -- examples/financial-system/global-financial-system.xml` |
| Financial subjects | 9 top-level subprocesses in the consolidated model |
| Original open questions | 41, as recorded in consolidated documentation |
| Answered questions | 6 within teaching scope, as recorded in consolidated documentation |
| Remaining open questions | 35 XML `oq:question` elements |
| Next intended knowledge revision | 1.4 — not yet created |
| Next investigation | How much liquidity should be retained after settlement? |
| Official BPMN XSD validation | Unverified |

The latest knowledge commit identifies model content; later documentation commits
may become repository HEAD without changing the knowledge revision. Counts of
original and answered questions come from the model's review record; the 35
remaining elements and nine subjects were counted in the current XML. The
`financial-knowledge-v1.0` tag contains 38 remaining questions after three answers;
revision 1.1 adds the fourth answer, leaving 37. Revision 1.2 adds the fifth
answer, leaving 36. Revision 1.3 adds the sixth answer, leaving 35.
Partially addressed questions remain open.

Revision 1.1 documents credit-loss provisions and charge-offs in Model 004,
including the distinction between a write-off and deposit-destroying repayment.
Revision 1.2 answers the general interaction of credit losses, deposit runs and
funding costs in Model 005. It adds an independent USD balance-sheet example,
compares borrowing with loss-making securities sales, and distinguishes liquidity
from equity and ongoing funding expense. The original question is retained with
its answer in documentation and removed from the open-question elements. The
process structure, identifiers and individual financial example files are unchanged.

Revision 1.3 answers the existing funding-availability question within
`m005_obtain`, Arrange additional settlement liquidity. Its new documentation
explains unsecured and secured funding, collateral eligibility, valuation,
haircuts, encumbrance, exposure headroom, pricing, maturity and operational
readiness. It includes independent capacity and stress calculations and an
alternative secured borrowing example using Model 005's opening balance sheet.
The original question wording is retained with the answer in documentation.

Next investigate the remaining question in the same subprocess: How much
liquidity should be retained after settlement? Regulatory requirements and
institution-specific funding arrangements remain open. These are learning
priorities, not software development commitments.

Revision 1.2 verification: JDK 21 clean Maven build; all seven reference and ten
financial model outputs checked against their stored printouts; consolidated
output regenerated and identical on a second run and via its dedicated launcher.
Existing process structure and all questions except the answered question were
preserved. Official XSD validation was not performed.


Revision 1.3 verification: JDK 21 clean Maven build; all seven reference and ten
financial model outputs matched their stored printouts after regeneration of the
consolidated output. Two consolidated runs were byte-for-byte identical, and the
dedicated launcher produced the same output. Nine subjects and 35 question
elements were verified; only the answered funding question was removed. All
identifiers, flows, lanes, conditions and other questions were preserved against
Revision 1.2. Capacity arithmetic and secured-loan balance sheets were checked.
Only consolidated XML, its printout, README and this status changed. Core software,
individual models and historical baselines remain unchanged. Official BPMN XSD
validation was not performed.

## Software architecture update — 2026-11-30

On branch `refactor/bpmn-process-model`, DOM interpretation was separated from
an immutable conceptual model and a model-only textual generator. Public parser
and model APIs prepare future Java viewer integration. All 17 existing XML
examples and their stored printouts are unchanged; their generated output matches
the captured pre-refactoring baseline. Dependency-free Maven regression checks
cover structural errors, model invariants, knowledge formatting, CLI and all
launchers. See [architecture](ARCHITECTURE.md) and
[verification report](REFACTORING-REPORT.md). This phase changes no financial
knowledge, historical acceptance files or viewer code. Review is required before
merging; no new software release or financial revision is declared.

## Unified application update — 2026-11-30

Branch `refactor/unified-process-architecture` adds model-only PDF generation to
`process`, following the model refactoring above. The existing parser, model and
textual generator remain unchanged. All 17 XML models and their stored printouts
remain unchanged; financial knowledge is still revision 1.3. The CLI supports
text, PDF and combined output from one parse. Existing text launchers retain their
behavior; a PDF launcher uses the same authoritative financial XML.

Verification: 210 textual and 2,553 graphical Maven checks; independent Poppler
checks for all 17 PDFs / 54 pages, including knowledge extraction and page/overlap
bounds, plus representative visual inspection. The old viewer repository and its
history remain unchanged. Review before merging; no archival or release has been
performed. See [UNIFICATION-REPORT.md](UNIFICATION-REPORT.md) for changes, limits
and the recommended coordinated software release 1.1.0.

## Software 2.0.0 acceptance — 2026-11-30

The user accepted the reviewed consolidation at `8fc4812` and authorized Software
2.0.0, release documentation, repeated verification and merging the full
consolidation branch into local `main`. The release uses
`local.dev:mavenproject7process:2.0.0`. The earlier model-refactoring and
consolidation sections above are historical review records; their proposed 1.1.0
numbering and pending-review status are superseded by this acceptance.

The architecture is the accepted foundation for further knowledge modeling.
Financial knowledge remains revision 1.3; no XML or stored printout changes are
part of this release. The 1.0 acceptance records and existing knowledge tag remain
preserved. See [RELEASE-2.0.0.md](RELEASE-2.0.0.md) for current verification and
known limits. Publishing, pushing, modifying or archiving `processviewer` are not
part of the local release/merge authorization.

## PDF simplification — 2.1.0-alpha.2

The user accepted the arrow-free guided renderer as the permanent PDF design.
It now implements the standard `PdfGenerator` byte-array API with independent
state per call. `Main --pdf`, `Diagram` and the PDF launcher retain their entry
points. The old layout/routing implementation, its geometry fixtures and the
transitional guided-specific APIs are removed from active source. Their history
remains preserved at `v2.0.0` and alpha.1 commit `a0ab38f`.

All 18 examples, stored printouts, semantic IDs, parser/model/text sources and
XML/text baseline hashes remain unchanged. Financial knowledge stays revision
1.3. Current design and verification are recorded in
[PDF-DESIGN.md](PDF-DESIGN.md) and
[RELEASE-2.1.0-alpha.2.md](RELEASE-2.1.0-alpha.2.md). Earlier sections above are
historical acceptance/review records, including their version recommendations.

## Authoritative artifacts

- [Global Financial System XML](examples/financial-system/global-financial-system.xml):
  authoritative working knowledge, consolidating nine financial subjects.
- [Global Financial System printout](examples/financial-system/global-financial-system.txt):
  generated reading representation; regenerate from XML rather than editing it.
- [Individual financial models](examples/financial-system/): original scoped
  examples; consolidated revisions do not automatically revise those files.

The root is a collection of related mechanisms, not a chronological global
workflow. Preserve each subject's assumptions and accounting scope.

## Resume work

1. Read this status, [README.md](README.md), [DESIGN-BASELINE.md](DESIGN-BASELINE.md),
   [BPMN-SUBSET.md](BPMN-SUBSET.md), and
   [AI-AUTHORING-GUIDE.md](AI-AUTHORING-GUIDE.md).
2. Check the current Git branch and working tree. Read the latest consolidated
   XML and printout; inspect existing questions and sources before researching.
3. From the project root with JDK 21 or newer, run:

   ```sh
   mvn clean package
   java -cp target/classes local.dev.mavenproject7process.Main examples/financial-system/global-financial-system.xml
   ```

   In NetBeans, **Run File** on `GlobalFinancialSystemLauncher.java` in
   `local.dev.mavenproject7process.launchers` reads the same model. Running
   `Main` without arguments loads Order Intake instead.
4. Agree the next knowledge investigation with the user. Research primary
   sources, incorporate supported answers into documentation at the appropriate
   scope, and retain unanswered or partially answered questions.
5. Regenerate the consolidated `.txt`, review it, verify deterministic output,
   and commit XML and printout together. Update this status to the new knowledge
   revision and verified counts. Preserve earlier baseline tags.

## Standing development boundaries

- Historical Software Version 1.0 remains preserved. The authorized architectural
  refactoring does not expand the frozen BPMN subset or question extension.
  Prefer documentation over vocabulary expansion.
- Preserve the dependency-free Java architecture, documentation support and
  permanent system printout capability.
- The explicitly authorized PDF consolidation is confined to `process`. Further
  software expansion requires demonstrated need and explicit user approval.
  The old viewer repository remains unchanged; modifying or archiving it requires
  separate authorization.
- Record software limitations as observations, not automatic development tasks.
- Preserve [VERSION-1.0-BASELINE.txt](VERSION-1.0-BASELINE.txt),
  [RELEASE-TESTS.txt](RELEASE-TESTS.txt), and the original baseline archive as
  historical records. They do not assert verification of later revisions.

**BPMN for structure. Documentation for knowledge. Open questions for uncertainty.**
