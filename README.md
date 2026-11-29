# BPMN Process Understanding — 1.0

A dependency-free Java command-line tool for human and AI review of semantic BPMN models. No viewer, network, execution engine or third-party libraries.

## Run
Requires Java 21 or newer. With no arguments, the program reads
`examples/references/reference-001/001-order-intake.xml` relative to the working
directory and reports that choice on stderr. Supply a filename to read another model.

From the extracted directory:

```sh
java -jar bpmn-process-understanding.jar examples/references/reference-001/001-order-intake.xml
java -jar bpmn-process-understanding.jar model.xml > model.txt
```

To rebuild with JDK 21 or newer:

```sh
mkdir -p out
javac --release 21 -d out src/*.java
jar --create --file bpmn-process-understanding.jar --main-class Main -C out .
```

Read DESIGN-BASELINE.md, BPMN-SUBSET.md and AI-AUTHORING-GUIDE.md before authoring. Source XML is never modified. Errors go to stderr and return a nonzero exit code. Output is UTF-8. See RELEASE-TESTS.txt for verification and limitations. Full official BPMN XSD conformance remains unverified; this product checks its restricted profile and structural references, not full BPMN semantics. Documentation formatting is now preserved rather than wrapped. Only expected files 004 and 005 changed from Increment 007 (documentation line breaks); 007 now matches its original expected output.
# process
