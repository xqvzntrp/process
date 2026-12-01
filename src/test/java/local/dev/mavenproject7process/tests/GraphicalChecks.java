package local.dev.mavenproject7process.tests;

import java.nio.charset.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import local.dev.mavenproject7process.*;
import local.dev.mavenproject7process.ProcessModel.*;

/** JDK-only PDF structure, content, layout migration and command-line regression checks. */
public final class GraphicalChecks {
    private static int checks;
    private static Path root;
    private static final Pattern STREAM = Pattern.compile("stream\n(.*?)endstream", Pattern.DOTALL);
    private static final Pattern TEXT = Pattern.compile("<([0-9A-F]*)> Tj");
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    public static void run(Path directory) throws Exception {
        root = directory;
        var baseline = new Properties();
        try (var in = GraphicalChecks.class.getResourceAsStream("/viewer-geometry.properties")) { baseline.load(in); }
        var tested = new HashSet<String>();
        var pdf = new PdfGenerator();
        try (var files = Files.walk(root.resolve("examples"))) {
            for (var xml : files.filter(p -> p.toString().endsWith(".xml")).sorted().toList()) {
                var model = new BpmnParser().parse(xml);
                byte[] bytes = pdf.generate(model);
                check(Arrays.equals(bytes, pdf.generate(model)), "Non-repeatable PDF: " + xml);
                structure(bytes, scopeCount(model.process()));
                String data = new String(bytes, StandardCharsets.US_ASCII);
                var stream = STREAM.matcher(data);
                var content = new StringBuilder();
                while (stream.find()) {
                    String page = stream.group(1), diagram = page.split("\nQ\n", 2)[0];
                    var decoded = decode(diagram);
                    String scope = decoded.get(2).split(" ")[0];
                    String key = root.relativize(xml).toString() + "@" + scope;
                    if (baseline.containsKey(key)) {
                        String geometry = String.join("\n", diagram.lines().skip(1).filter(l -> !l.contains(" BT ")).toList());
                        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(geometry.getBytes(StandardCharsets.US_ASCII)));
                        check(hash.equals(baseline.getProperty(key)), "Diagram geometry changed: " + key);
                        tested.add(key);
                    }
                    for (String row : decode(page)) {
                        if (!row.matches("(Open questions|Documentation|Lane register|Flow register)( \\(continued\\))?"))
                            content.append(row.replaceAll("\\s", ""));
                    }
                }
                knowledge(model.process(), content.toString());
            }
        }
        check(tested.size() == baseline.size(), "Not all old viewer scopes were compared");
        directApi(pdf);
        cli();
        System.out.println("PASS graphical regression: " + checks + " checks; 18 PDFs, " + tested.size()
                + " original diagram geometries, content, deterministic bytes, CLI and XML overwrite protection");
    }
    private static int scopeCount(FlowElementsContainer scope) {
        int count = 1;
        for (var node : scope.flowNodes()) if (node instanceof SubProcess sub) count += scopeCount(sub);
        return count;
    }
    private static List<String> decode(String stream) {
        var result = new ArrayList<String>();
        var matcher = TEXT.matcher(stream);
        while (matcher.find()) result.add(new String(HexFormat.of().parseHex(matcher.group(1)), Charset.forName("windows-1252")));
        return result;
    }
    private static void structure(byte[] bytes, int pages) {
        String data = new String(bytes, StandardCharsets.US_ASCII);
        check(data.startsWith("%PDF-1.4\n") && data.endsWith("%%EOF\n"), "Malformed PDF framing");
        var start = Pattern.compile("startxref\n(\\d+)\n%%EOF").matcher(data);
        check(start.find(), "No xref offset");
        int offset = Integer.parseInt(start.group(1));
        check(data.startsWith("xref\n", offset), "Incorrect xref offset");
        String[] xref = data.substring(offset).split("\n");
        int objects = Integer.parseInt(xref[1].split(" ")[1]);
        for (int i = 1; i < objects; i++) {
            int pos = Integer.parseInt(xref[i + 2].substring(0, 10));
            check(data.startsWith(i + " 0 obj\n", pos), "Invalid object offset: " + i);
        }
        check(data.contains("/Count " + pages + " /Kids"), "Incorrect scope/page count");
    }
    private static void contains(String content, String value, String label) {
        check(content.contains(value.replaceAll("\\s", "")), "Missing PDF " + label + ": " + value);
    }
    private static void knowledge(BaseElement element, String content) {
        contains(content, element.id(), "identifier");
        if (!element.name().isBlank()) contains(content, element.name(), "name");
        for (String doc : element.documentation()) contains(content, doc, "documentation");
        for (String question : element.openQuestions()) contains(content, question, "question");
        if (element instanceof SequenceFlow flow) {
            contains(content, "From: " + flow.source().id(), "source");
            contains(content, "To: " + flow.target().id(), "target");
            flow.condition().ifPresent(c -> contains(content, "Condition: " + c, "condition"));
        }
        if (element instanceof Gateway gateway)
            contains(content, "Gateway direction: " + gateway.direction().xmlName, "direction");
        if (element instanceof FlowElementsContainer scope) {
            for (var lane : scope.lanes()) {
                knowledge(lane, content);
                for (var node : lane.flowNodeRefs()) contains(content, "Member: " + node.id(), "lane member");
            }
            for (var child : scope.flowElements()) knowledge(child, content);
        }
    }
    private static void directApi(PdfGenerator pdf) {
        var task = new Task("t", "Café (credit) \\ account", List.of("@literal note", "Column    Value\nCash      100"), List.of("What remains?"));
        var flow = new SequenceFlow("self", "Again", List.of(), List.of(), task, task, Optional.of("if known"));
        var empty = new SubProcess("empty", "Undefined", List.of(), List.of(), List.of(), List.of());
        var rootProcess = new ProcessModel.Process("root", "API model", List.of("Root notes"), List.of(),
                List.of(task, flow, empty), List.of(new LaneSet("ls", List.of(new Lane("lane", "Owner", List.of(task))))));
        var model = new ProcessModel("", "urn:api", rootProcess);
        var bytes = pdf.generate(model);
        structure(bytes, 2);
        var rows = decode(new String(bytes, StandardCharsets.US_ASCII));
        check(rows.contains("@literal note"), "Authored @ was interpreted as a heading marker");
        check(rows.contains("Column    Value"), "Table spacing lost");
        check(rows.contains("Undefined subprocess. No internal flow nodes recorded."), "Undefined subprocess page missing");
        check(new TextualGenerator().generate(model).contains("@literal note"), "Shared model lost knowledge");
        try {
            pdf.generate(new ProcessModel("", "u", new ProcessModel.Process("p", "Unicode 漢", List.of(), List.of(), List.of(), List.of())));
            throw new AssertionError("Unsupported PDF character accepted");
        } catch (IllegalArgumentException e) { check(e.getMessage().contains("Unsupported PDF character"), "Wrong character diagnostic"); }
    }
    private record Run(int status, String out, String err) { }
    private static Run run(String main, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.awt.headless=true", "-cp", root.resolve("target/classes").toString(), "local.dev.mavenproject7process." + main));
        command.addAll(List.of(args));
        var err = Files.createTempFile(root.resolve("target"), "pdf-stderr-", ".txt");
        try {
            var child = new ProcessBuilder(command).directory(root.toFile()).redirectError(err.toFile()).start();
            String out = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new Run(child.waitFor(), out, Files.readString(err));
        } finally { Files.delete(err); }
    }
    private static void success(Run run) { check(run.status() == 0 && run.out().isEmpty() && run.err().isEmpty(), "CLI generation failed: " + run); }
    private static void failure(Run run) { check(run.status() != 0 && run.out().isEmpty() && run.err().startsWith("ERROR:"), "CLI failure contract: " + run); }
    private static void cli() throws Exception {
        Path dir = root.resolve("target/pdf-regression"); Files.createDirectories(dir);
        Path xml = root.resolve("examples/references/reference-007/007-purchase-request-management.xml");
        byte[] original = Files.readAllBytes(xml);
        Path text = dir.resolve("out.txt"), pdf = dir.resolve("out.pdf");
        success(run("Main", xml.toString(), "--text", text.toString(), "--pdf", pdf.toString()));
        var model = new BpmnParser().parse(xml);
        check(Files.readString(text).equals(new TextualGenerator().generate(model)), "Combined text differs");
        check(Arrays.equals(Files.readAllBytes(pdf), new PdfGenerator().generate(model)), "Combined PDF differs");
        success(run("Main", xml.toString(), "--pdf", pdf.toString(), "--text", text.toString()));
        success(run("Main", xml.toString(), "--text", text.toString()));
        success(run("Diagram", xml.toString(), pdf.toString()));
        failure(run("Diagram", xml.toString()));
        failure(run("Main", xml.toString(), "--pdf", xml.toString()));
        failure(run("Main", xml.toString(), "--text", dir.resolve("another.XML").toString()));
        failure(run("Main", xml.toString(), "--pdf", dir.resolve("another.bpmn").toString()));
        failure(run("Main", xml.toString(), "--text", pdf.toString(), "--pdf", pdf.toString()));
        failure(run("Main", xml.toString(), "--unknown", pdf.toString()));
        failure(run("Main", xml.toString(), "--pdf"));
        failure(run("Main", xml.toString(), "--pdf", pdf.toString(), "--pdf", pdf.toString()));
        failure(run("Main", xml.toString(), "--pdf", dir.toString()));
        Path symlink = dir.resolve("source-alias.pdf"), hardlink = dir.resolve("source-hardlink.pdf");
        Files.deleteIfExists(symlink); Files.deleteIfExists(hardlink);
        Files.createSymbolicLink(symlink, xml); Files.createLink(hardlink, xml);
        try {
            failure(run("Main", xml.toString(), "--pdf", symlink.toString()));
            failure(run("Main", xml.toString(), "--pdf", hardlink.toString()));
        } finally { Files.delete(symlink); Files.delete(hardlink); }
        Path alias = dir.resolve("directory-alias"); Files.deleteIfExists(alias); Files.createSymbolicLink(alias, dir);
        try {
            failure(run("Main", xml.toString(), "--text", dir.resolve("new.txt").toString(), "--pdf", alias.resolve("new.txt").toString()));
        } finally { Files.delete(alias); }
        check(Arrays.equals(original, Files.readAllBytes(xml)), "Authoritative XML was modified");
        // A PDF failure must not leave the text representation partly updated.
        Path bad = dir.resolve("unicode.xml");
        Files.writeString(bad, "<definitions xmlns=\"" + BpmnElementType.NAMESPACE + "\" targetNamespace=\"u\"><process id=\"p\" name=\"漢\"/></definitions>");
        Files.writeString(text, "KEEP"); Files.writeString(pdf, "KEEP PDF");
        failure(run("Main", bad.toString(), "--text", text.toString(), "--pdf", pdf.toString()));
        check(Files.readString(text).equals("KEEP") && Files.readString(pdf).equals("KEEP PDF"), "Generation failure changed outputs");
        success(run("launchers.GlobalFinancialSystemPdfLauncher"));
        check(Files.size(root.resolve("target/global-financial-system.pdf")) > 0, "PDF launcher did not generate");
    }
}
