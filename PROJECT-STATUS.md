# Project status

Status recorded: 2026-11-29. Update this document when knowledge advances;
retain historical software acceptance records unchanged.

## Current state

| Property | State |
|---|---|
| Core software | Version 1.0 — accepted and frozen |
| Maven artifact version | `1.0-SNAPSHOT` (unchanged) |
| Financial knowledge revision | 1.1 |
| Knowledge baseline tag | `financial-knowledge-v1.0` |
| Latest knowledge commit | `7dd0fc076d6880339093c171a6a5d2b96ed00bb1` — Revision 1.1 |
| Financial subjects | 9 top-level subprocesses in the consolidated model |
| Original open questions | 41, as recorded in consolidated documentation |
| Answered questions | 4 within teaching scope, as recorded in consolidated documentation |
| Remaining open questions | 37 XML `oq:question` elements |
| Next intended knowledge revision | 1.2 — not yet created |
| Next investigation | Credit losses, deposit runs and funding costs; extend the existing 1.1 findings |
| Official BPMN XSD validation | Unverified |

The latest knowledge commit identifies model content; later documentation commits
may become repository HEAD without changing the knowledge revision. Counts of
original and answered questions come from the model's review record; the 37
remaining elements and nine subjects were counted in the current XML. The
`financial-knowledge-v1.0` tag contains 38 remaining questions after three answers;
revision 1.1 adds the fourth answer, leaving 37. Partially addressed questions
remain open.

Revision 1.1 documents credit-loss provisions and charge-offs in Model 004,
including the distinction between a write-off and deposit-destroying repayment.
Further investigation should build on that material, particularly unresolved
stress, deposit-run and funding-cost mechanics. These are learning priorities,
not software development commitments.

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

- Core software Version 1.0 is finished; the BPMN subset and question extension
  are frozen. Prefer documentation over vocabulary expansion.
- Preserve the dependency-free Java architecture, documentation support and
  permanent system printout capability.
- Do not begin viewer development. Further software changes, including
  launcher changes, require demonstrated need and explicit user approval.
- Record software limitations as observations, not automatic development tasks.
- Preserve [VERSION-1.0-BASELINE.txt](VERSION-1.0-BASELINE.txt),
  [RELEASE-TESTS.txt](RELEASE-TESTS.txt), and the original baseline archive as
  historical records. They do not assert verification of later revisions.

**BPMN for structure. Documentation for knowledge. Open questions for uncertainty.**
