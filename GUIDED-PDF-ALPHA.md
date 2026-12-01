> Historical alpha.1 record. The guided renderer became the sole `PdfGenerator`
> in 2.1.0-alpha.2. Use the [current design](PDF-DESIGN.md), standard `Main --pdf`
> CLI and [alpha.2 release notes](RELEASE-2.1.0-alpha.2.md). Commands and validation
> counts below describe earlier builds; they are not current verification claims.

# Guided PDF integration preview
Additive experimental renderer; existing CLI and version unchanged.
Compile with JDK 21: `javac -d target/classes $(find src/main/java -name '*.java')`
Run: `java -cp target/classes local.dev.mavenproject7process.GuidedPdfMain input.xml output.pdf`
All 17 example XML files generated successfully with original parser and model. PDF destination page checks passed. Not release-ready: pagination, long labels, WinAnsi character coverage, documentation formatting and full visual verification remain outstanding.

Refinement build: empty question registers and unused lane rows removed; full non-subprocess activity names and IDs included in knowledge registers; Courier font resource added for documentation. All 17 examples compiled/generated and destination page ranges checked. Global document 115 pages; purchase 13 pages. Full documentation fidelity, encoding and visual regression remain open. Not a release.

Collection refinement: scopes with members and no sequence flows now use a three-column directory (12 members per page). All 17 examples compiled and generated; internal destination pages checked. Global PDF 113 pages. Directory lane assignments are not displayed; full fidelity and regression testing remain open.

Fidelity pass: explicit element IDs, gateway directions, lane membership, sequence endpoints and absent conditions in registers; unsupported WinAnsi code points represented as [U+XXXX]. All 17 examples generated; original regression suite passed 210 + 2553 checks. Full text fidelity and visual coverage remain open.

Arrow-free build: removed direct arrow routing; fixed grid and FROM/NEXT links retained. See GUIDED-PDF-DESIGN.md.

Validation: Java 21 compilation; 17 example PDFs; 1716 valid destination pages; all PDF drawing paths rectangular; legacy regression 210 + 2553 checks passed. Page 40 visually inspected.

Compact build: fixed row height 80 pt (previously 105), card height 70 pt (previously 95), eight slots per page instead of six. Font sizes unchanged. Long card names may abbreviate sooner; full names in registers. All 17 examples generated; sampled page 40 visually inspected.
