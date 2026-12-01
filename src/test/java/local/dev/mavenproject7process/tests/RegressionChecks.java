package local.dev.mavenproject7process.tests;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import local.dev.mavenproject7process.*;
import local.dev.mavenproject7process.ProcessModel.*;

/** Dependency-free checks run by Maven's test phase. Failures throw, without relying on -ea. */
public final class RegressionChecks {
    private static Path root;
    private static int checks;
    private static int invalidCases;
    private static final BpmnParser PARSER = new BpmnParser();
    private static final TextualGenerator TEXT = new TextualGenerator();
    private static final String NS = BpmnElementType.NAMESPACE;
    private static final String OQ = BpmnExtensionType.NAMESPACE;

    public static void main(String[] args) throws Exception {
        root = Path.of(args[0]);
        examples();
        structure();
        invalidInputs();
        modelApi();
        cli();
        System.out.println("PASS process regression: " + checks + " checks; 18 baseline examples, "
                + invalidCases + " invalid XML cases, public API, CLI and all 8 launchers");
        GraphicalChecks.run(root);
        GuidedPdfChecks.run(root);
    }
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    private static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    private static void examples() throws Exception {
        var manifest = new Properties();
        try (var in = RegressionChecks.class.getResourceAsStream("/baseline.properties")) { manifest.load(in); }
        try (var paths = Files.walk(root.resolve("examples"))) {
            check(paths.filter(p -> p.toString().endsWith(".xml")).count() == manifest.size(), "Example inventory changed");
        }
        for (String file : new TreeSet<>(manifest.stringPropertyNames())) {
            var xml = root.resolve(file);
            var hashes = manifest.getProperty(file).split(",");
            check(hash(Files.readAllBytes(xml)).equals(hashes[0]), "XML changed: " + file);
            var model = PARSER.parse(xml);
            var actual = TEXT.generate(model);
            var expected = Path.of(xml.toString().replace(".xml", file.contains("/references/") ? ".expected.txt" : ".txt"));
            check(actual.equals(Files.readString(expected)), "Stored printout mismatch: " + file);
            check(hash(actual.getBytes(StandardCharsets.UTF_8)).equals(hashes[1]), "Pre-refactor output mismatch: " + file);
            check(actual.equals(TEXT.generate(PARSER.parse(xml))), "Repeated parse/output mismatch: " + file);
            check(actual.equals(TEXT.generate(model)), "Repeated generation mismatch: " + file);
            var firstRun = run("Main", file);
            check(firstRun.status() == 0 && firstRun.stderr().isEmpty() && firstRun.stdout().equals(actual),
                    "CLI example mismatch: " + file);
            check(firstRun.equals(run("Main", file)), "Repeated CLI execution mismatch: " + file);
        }
    }
    private static String xml(String body) {
        return "<definitions xmlns=\"" + NS + "\" xmlns:oq=\"" + OQ
                + "\" targetNamespace=\"urn:test\"><process id=\"p\">" + body + "</process></definitions>";
    }
    private static ProcessModel parse(String text) throws Exception {
        Path dir = root.resolve("target/regression-inputs");
        Files.createDirectories(dir);
        Path file = Files.createTempFile(dir, "case-", ".xml");
        try { Files.writeString(file, text); return PARSER.parse(file); }
        finally { Files.delete(file); }
    }
    private static void rejected(String text, String diagnostic) throws Exception {
        invalidCases++;
        try { parse(text); throw new AssertionError("Accepted invalid XML: " + diagnostic); }
        catch (IllegalArgumentException | org.xml.sax.SAXException e) {
            check(e.getMessage().contains(diagnostic), "Wrong diagnostic: " + e.getMessage());
        }
    }
    private static final String RICH = """
            <documentation>
                Opening  words
                  indented

                Last line.
            </documentation>
            <documentation/>
            <documentation>Second block</documentation>
            <extensionElements><oq:question>  What   remains? </oq:question></extensionElements>
            <laneSet id="ls"><lane id="l" name="Owner"><flowNodeRef>sub</flowNodeRef></lane></laneSet>
            <sequenceFlow id="outer" sourceRef="start" targetRef="sub"><conditionExpression/></sequenceFlow>
            <startEvent id="start"/>
            <subProcess id="sub" name="Nested">
              <extensionElements><oq:question>Subprocess uncertainty</oq:question></extensionElements>
              <laneSet id="innerls"><lane id="innerl"><flowNodeRef>a</flowNodeRef></lane></laneSet>
              <task id="a"><documentation>Task details</documentation></task>
              <exclusiveGateway id="g" gatewayDirection="Mixed"/>
              <parallelGateway id="pg" gatewayDirection="Converging"/>
              <endEvent id="end"/>
              <subProcess id="empty"/>
              <sequenceFlow id="f" sourceRef="a" targetRef="g">
                <documentation>Flow meaning</documentation>
                <extensionElements><oq:question>Which branch?</oq:question></extensionElements>
                <conditionExpression>  if   known </conditionExpression>
              </sequenceFlow>
              <sequenceFlow id="cycle" sourceRef="g" targetRef="a"/>
            </subProcess>
            """;
    private static void structure() throws Exception {
        var model = parse(xml(RICH));
        var p = model.process();
        check(!(Object.class.cast(p) instanceof FlowNode), "Root is a flow node");
        check(p.flowElements().getFirst() instanceof SequenceFlow, "Flow element authored order lost");
        var sub = (SubProcess) model.element("sub").orElseThrow();
        check(sub instanceof Activity && sub.isDefined(), "Subprocess activity/container roles lost");
        check(!((SubProcess) model.element("empty").orElseThrow()).isDefined(), "Undefined subprocess lost");
        check(p.sequenceFlows().getFirst().target() == sub, "Subprocess is not an outer endpoint");
        check(p.sequenceFlows().getFirst().condition().equals(Optional.of("")), "Empty condition lost");
        check(p.lanes().getFirst().flowNodeRefs().getFirst() == sub, "Outer lane identity lost");
        check(sub.lanes().getFirst().flowNodeRefs().getFirst() == model.element("a").orElseThrow(), "Inner lane identity lost");
        check(p.documentation().equals(List.of("Opening  words\n  indented\n\nLast line.", "", "Second block")), "Documentation formatting lost");
        check(p.openQuestions().equals(List.of("What remains?")), "Root question normalization lost");
        check(sub.openQuestions().equals(List.of("Subprocess uncertainty")), "Subprocess question lost");
        check(sub.sequenceFlows().getFirst().condition().equals(Optional.of("if known")), "Condition normalization lost");
        check(sub.sequenceFlows().getFirst().openQuestions().equals(List.of("Which branch?")), "Flow question lost");
        check(sub.sequenceFlows().get(1).target() == model.element("a").orElseThrow(), "Sequence cycle lost");
        String output = TEXT.generate(model);
        check(output.contains("Opening  words\n    indented\n\n  Last line.\n\n\n  Second block"), "Print documentation formatting lost");
        check(output.contains("Direction: Mixed") && output.contains("Direction: Converging") && output.contains("Type: End Event"), "Gateway/event output lost");
        check(output.contains("Internal Process: Undefined") && output.contains("Which branch?"), "Knowledge output lost");
        // Prefix independence and each gateway direction for each supported gateway type.
        check(parse("<b:definitions xmlns:b=\"" + NS + "\" targetNamespace=\"u\"><b:process id=\"p\"/></b:definitions>").process().id().equals("p"), "Prefix dependence");
        for (String type : List.of("exclusiveGateway", "parallelGateway")) {
            for (var direction : BpmnGatewayDirection.values()) {
                var m = parse(xml("<" + type + " id=\"g\" gatewayDirection=\"" + direction.xmlName + "\"/>"));
                check(((Gateway)m.element("g").orElseThrow()).direction() == direction, "Direction lost");
            }
        }
        var defaultGateway = (Gateway) parse(xml("<exclusiveGateway id=\"g\"/>")).element("g").orElseThrow();
        check(defaultGateway.direction() == BpmnGatewayDirection.UNSPECIFIED, "Default direction lost");
        check(parse(xml("")).process().flowElements().isEmpty(), "Empty process rejected");
        check(parse(xml("").replace("id=\"p\"", "id=\"p\" isExecutable=\"0\"")).process().id().equals("p"), "Non-executable 0 rejected");
        check(parse(xml("").replace("id=\"p\"", "id=\"p\" isExecutable=\"false\"")).process().id().equals("p"), "Non-executable false rejected");
        var self = parse(xml("<task id=\"t\"/><sequenceFlow id=\"self\" sourceRef=\"t\" targetRef=\"t\"/>"));
        check(self.process().sequenceFlows().getFirst().source() == self.process().sequenceFlows().getFirst().target(), "Self loop rejected");
    }
    private static void invalidInputs() throws Exception {
        rejected(xml("<task id=\"a\"/><task id=\"a\"/>"), "Invalid or duplicate ID");
        rejected(xml("<task/>"), "Missing ID");
        rejected(xml("<task id=\"bad id\"/>"), "Invalid or duplicate ID");
        rejected(xml("<task id=\"a\"/><subProcess id=\"s\"><task id=\"a\"/></subProcess>"), "Invalid or duplicate ID");
        rejected(xml("<laneSet id=\"p\"/>"), "Invalid or duplicate ID");
        rejected(xml("").replace("targetNamespace=\"urn:test\"", "id=\"p\" targetNamespace=\"urn:test\""), "Invalid or duplicate ID");
        rejected(xml("<task id=\"a\"/><sequenceFlow id=\"f\" sourceRef=\"missing\" targetRef=\"a\"/>"), "Invalid flow reference: f/sourceRef");
        rejected(xml("<task id=\"a\"/><sequenceFlow id=\"f\" sourceRef=\"a\" targetRef=\"p\"/>"), "Invalid flow reference: f/targetRef");
        rejected(xml("<subProcess id=\"s\"><task id=\"a\"/></subProcess><sequenceFlow id=\"f\" sourceRef=\"s\" targetRef=\"a\"/>"), "Invalid flow reference");
        rejected(xml("<task id=\"a\"/><subProcess id=\"s\"><task id=\"b\"/><sequenceFlow id=\"f\" sourceRef=\"a\" targetRef=\"b\"/></subProcess>"), "Invalid flow reference");
        rejected(xml("<subProcess id=\"s\"><task id=\"a\"/></subProcess><subProcess id=\"t\"><task id=\"b\"/><sequenceFlow id=\"f\" sourceRef=\"a\" targetRef=\"b\"/></subProcess>"), "Invalid flow reference");
        rejected(xml("<laneSet id=\"ls\"><lane id=\"l\"><flowNodeRef>missing</flowNodeRef></lane></laneSet>"), "Invalid lane reference");
        rejected(xml("<laneSet id=\"ls\"><lane id=\"l\"><flowNodeRef>a</flowNodeRef></lane></laneSet><subProcess id=\"s\"><task id=\"a\"/></subProcess>"), "Invalid lane reference");
        rejected(xml("<laneSet id=\"ls\"><lane id=\"l\"><flowNodeRef>a</flowNodeRef></lane><lane id=\"m\"><flowNodeRef>a</flowNodeRef></lane></laneSet><task id=\"a\"/>"), "Multiple lane assignments");
        rejected(xml("<task id=\"a\"/><serviceTask id=\"b\"/>"), "Unsupported child");
        rejected(xml("<task id=\"a\" custom=\"x\"/>"), "Unsupported attribute");
        rejected(xml("<task id=\"a\"><documentation><task id=\"b\"/></documentation></task>"), "Unsupported child");
        rejected(xml("unexpected"), "Unexpected text");
        rejected(xml("<task id=\"a\" xmlns=\"urn:wrong\"/>"), "Unsupported namespace");
        rejected(xml("<extensionElements><question>Q</question></extensionElements>"), "Unsupported namespace");
        rejected(xml("<extensionElements/><extensionElements/>"), "Multiple extensionElements");
        rejected(xml("<task id=\"a\"/><sequenceFlow id=\"f\" sourceRef=\"a\" targetRef=\"a\"><conditionExpression/><conditionExpression/></sequenceFlow>"), "Multiple conditions");
        rejected(xml("<exclusiveGateway id=\"g\" gatewayDirection=\"Other\"/>"), "Unsupported gateway direction");
        rejected(xml("").replace("id=\"p\"", "id=\"p\" isExecutable=\"true\""), "Only non-executable");
        rejected(xml("").replace("targetNamespace=\"urn:test\"", ""), "Missing targetNamespace");
        rejected(xml("").replace("</definitions>", "<process id=\"second\"/></definitions>"), "Expected exactly one process");
        rejected("<definitions xmlns=\"" + NS + "\" targetNamespace=\"u\"/>", "Expected exactly one process");
        rejected("<process xmlns=\"" + NS + "\" id=\"p\"/>", "Expected BPMN definitions");
        rejected("<!DOCTYPE definitions [<!ENTITY x SYSTEM 'file:///nonexistent'>]>" + xml(""), "DOCTYPE");
        rejected("<broken>", "XML document structures");
    }
    @FunctionalInterface private interface Action { void run(); }
    private static void fails(Action action, Class<? extends Throwable> expected, String label) {
        try { action.run(); throw new AssertionError("Accepted " + label); }
        catch (Throwable e) { check(expected.isInstance(e), "Wrong exception for " + label + ": " + e); }
    }
    private static Task task(String id) { return new Task(id, "", List.of(), List.of()); }
    private static ProcessModel.Process process(List<FlowElement> elements, List<LaneSet> lanes) {
        return new ProcessModel.Process("p", "", List.of(), List.of(), elements, lanes);
    }
    private static void modelApi() {
        var a = task("a"); var b = task("b");
        var flow = new SequenceFlow("f", "", List.of(), List.of(), a, b, Optional.empty());
        var back = new SequenceFlow("back", "", List.of(), List.of(), b, a, Optional.empty());
        var elements = new ArrayList<FlowElement>(List.of(a, flow, b, back));
        var p = process(elements, List.of());
        var m = new ProcessModel("d", "urn:api", p);
        elements.clear();
        check(p.flowElements().size() == 4 && m.element("a").orElseThrow() == a, "Mutable input leaked");
        check(TEXT.generate(m).contains("[back]"), "Model-only generation failed");
        fails(() -> p.flowElements().clear(), UnsupportedOperationException.class, "mutable flow list");
        fails(() -> a.documentation().add("changed"), UnsupportedOperationException.class, "mutable documentation");
        fails(() -> process(List.of(a, flow), List.of()), IllegalArgumentException.class, "cross-scope endpoint");
        fails(() -> process(List.of(a, new SequenceFlow("x", "", List.of(), List.of(), task("a"), a, Optional.empty())), List.of()), IllegalArgumentException.class, "impostor endpoint with same ID");
        fails(() -> process(List.of(a), List.of(new LaneSet("ls", List.of(new Lane("l", "", List.of(b)))))), IllegalArgumentException.class, "cross-scope lane");
        fails(() -> process(List.of(a), List.of(new LaneSet("ls", List.of(new Lane("l", "", List.of(a, a)))))), IllegalArgumentException.class, "duplicate lane membership");
        fails(() -> new ProcessModel("", "u", process(List.of(a, task("a")), List.of())), IllegalArgumentException.class, "duplicate node IDs");
        fails(() -> new ProcessModel("a", "u", p), IllegalArgumentException.class, "definitions ID collision");
        fails(() -> new ProcessModel("", " ", p), IllegalArgumentException.class, "missing target namespace");
        fails(() -> task("bad id"), IllegalArgumentException.class, "invalid model ID");
        var sub = new SubProcess("s", "", List.of(), List.of(), List.of(a), List.of());
        fails(() -> new ProcessModel("", "u", process(List.of(sub, sub), List.of())), IllegalArgumentException.class, "shared containment");
        fails(() -> new ProcessModel("", "u", process(List.of(sub, a), List.of())), IllegalArgumentException.class, "node shared by parent and child");
        check(BaseElement.class.isSealed() && FlowElementsContainer.class.isSealed(), "Uncontrolled containment implementation");
        // Immutable construction and sealed final leaves provide no operation that can make a containment cycle.
    }
    private record Run(int status, String stdout, String stderr) { }
    private static Run run(String mainClass, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", root.resolve("target/classes").toString(), "local.dev.mavenproject7process." + mainClass));
        command.addAll(List.of(args));
        Path err = Files.createTempFile(root.resolve("target"), "stderr-", ".txt");
        try {
            var child = new ProcessBuilder(command).directory(root.toFile()).redirectError(err.toFile()).start();
            String out = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new Run(child.waitFor(), out, Files.readString(err));
        } finally { Files.delete(err); }
    }
    private static void cli() throws Exception {
        var fallback = run("Main");
        var expected = Files.readString(root.resolve("examples/references/reference-001/001-order-intake.expected.txt"));
        check(fallback.status() == 0 && fallback.stdout().equals(expected) && fallback.stderr().startsWith("No BPMN XML file supplied"), "CLI fallback changed");
        var explicit = run("Main", "examples/references/reference-001/001-order-intake.xml");
        check(explicit.status() == 0 && explicit.stdout().equals(expected) && explicit.stderr().isEmpty(), "Explicit CLI failed");
        for (String[] args : List.of(new String[]{"a", "b"}, new String[]{"target/missing-model.xml"})) {
            var failed = run("Main", args);
            check(failed.status() != 0 && failed.stdout().isEmpty() && failed.stderr().startsWith("ERROR: "), "CLI failure contract changed");
        }
        Path bad = root.resolve("target/bad-model.xml");
        try {
            // The error is nested after a valid root node; no partial root output may escape.
            Files.writeString(bad, xml("<task id=\"a\"/><subProcess id=\"s\"><sequenceFlow id=\"f\" sourceRef=\"a\" targetRef=\"a\"/></subProcess>"));
            var failed = run("Main", bad.toString());
            check(failed.status() != 0 && failed.stdout().isEmpty() && failed.stderr().contains("Invalid flow reference"), "Partial output on nested failure");
            Files.writeString(bad, "<broken>");
            failed = run("Main", bad.toString());
            check(failed.status() != 0 && failed.stdout().isEmpty() && failed.stderr().startsWith("ERROR: "), "Malformed CLI error contract");
        } finally { Files.delete(bad); }
        var launchers = Map.of(
            "BankCapitalLiquidity", "bank-capital-liquidity", "CapitalMarkets", "capital-markets",
            "CentralBankOperations", "central-bank-operations", "GlobalFinancialSystem", "global-financial-system",
            "GovernmentBorrowingSpending", "government-borrowing-spending", "InterbankPayments", "interbank-payments",
            "InternationalFinance", "international-finance", "LoanRepayment", "loan-repayment");
        for (var entry : launchers.entrySet()) {
            var result = run("launchers." + entry.getKey() + "Launcher");
            check(result.status() == 0 && result.stderr().isEmpty()
                    && result.stdout().equals(Files.readString(root.resolve("examples/financial-system/" + entry.getValue() + ".txt"))),
                    "Launcher changed: " + entry.getKey());
        }
    }
}
