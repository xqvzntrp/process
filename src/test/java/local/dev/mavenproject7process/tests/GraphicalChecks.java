package local.dev.mavenproject7process.tests;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.*;
import local.dev.mavenproject7process.ProcessModel.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import local.dev.mavenproject7process.*;

/** Accepted arrow-free renderer: content, navigation, isolation, compatibility and output safety. */
public final class GraphicalChecks {
    private static int checks;
    private static Path root, directory;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void run(Path project) throws Exception {
        root = project;
        directory = root.resolve("target/pdf-regression");
        Files.createDirectories(directory);
        int examples = 0;
        var baseline = new Properties();
        try (var in = GraphicalChecks.class.getResourceAsStream("/pdf-baseline.properties")) { baseline.load(in); }
        var pdf = new PdfGenerator();
        try (var files = Files.walk(root.resolve("examples"))) {
            for (Path xml : files.filter(p -> p.toString().endsWith(".xml")).sorted().toList()) {
                var model = new BpmnParser().parse(xml);
                Path output = directory.resolve(xml.getFileName() + ".pdf");
                byte[] first = pdf.generate(model);
                Files.write(output, first);
                check(Arrays.equals(first, pdf.generate(model)), "Non-deterministic PDF: " + xml);
                String key = root.relativize(xml).toString();
                check(hash(first).equals(baseline.getProperty(key)), "Accepted alpha.1 PDF changed: " + xml);
                structure(first);
                knowledge(model.process(), bodyContent(first));
                examples++;
            }
        }
        check(examples == 18 && examples == baseline.size(), "PDF example inventory");
        directApi();
        isolation();
        cli();
        unicode();
        System.out.println("PASS PDF regression: " + checks + " checks; " + examples
                + " accepted PDFs, content, navigation, deterministic bytes, concurrent API, CLI and overwrite protection");
    }

    private static void structure(byte[] bytes) {
        String data = new String(bytes, WIN_ANSI);
        check(data.startsWith("%PDF-1.4\n") && data.endsWith("%%EOF\n"), "PDF framing");
        var start = Pattern.compile("startxref\\n(\\d+)\\n%%EOF").matcher(data);
        check(start.find(), "PDF xref missing");
        int offset = Integer.parseInt(start.group(1));
        check(data.startsWith("xref\n", offset), "PDF xref offset");
        String[] xref = data.substring(offset).split("\n");
        int objects = Integer.parseInt(xref[1].split(" ")[1]);
        for (int i = 1; i < objects; i++) {
            int position = Integer.parseInt(xref[i + 2].substring(0, 10));
            check(data.startsWith(i + " 0 obj\n", position), "PDF object offset: " + i);
        }
        Set<String> pages = new HashSet<>();
        var page = Pattern.compile("(?m)^(\\d+) 0 obj\\n<< /Type /Page /Parent").matcher(data);
        while (page.find()) pages.add(page.group(1));
        check(!pages.isEmpty(), "No PDF pages");
        var drawing = Pattern.compile("stream\\n(.*?)endstream", Pattern.DOTALL).matcher(data);
        while (drawing.find()) {
            for (String command : drawing.group(1).split("\\n")) {
                check(command.contains("BT ") && command.endsWith(" Tj ET") || command.endsWith(" re B") || command.isBlank(),
                        "Unexpected drawing path (arrows/routing are not supported): " + command);
            }
        }
        var rectangles = Pattern.compile("/Rect \\[([0-9.]+) ([0-9.]+) ([0-9.]+) ([0-9.]+)\\]").matcher(data);
        while (rectangles.find()) {
            double x = Double.parseDouble(rectangles.group(1)), y = Double.parseDouble(rectangles.group(2));
            double right = Double.parseDouble(rectangles.group(3)), top = Double.parseDouble(rectangles.group(4));
            check(x >= 0 && y >= 0 && right >= x && right <= 1190 && top >= y && top <= 842,
                    "Navigation rectangle outside page");
        }
        var destination = Pattern.compile("/Dest \\[(\\d+) 0 R /XYZ").matcher(data);
        while (destination.find()) check(pages.contains(destination.group(1)), "PDF link targets a non-page object");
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
        failure(run("Main", xml.toString(), "--pdf", dir.resolve("another.bpmn2").toString()));
        failure(run("Main", xml.toString(), "--pdf", dir.resolve("missing/out.pdf").toString()));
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
        Path other = dir.resolve("other.XML"), xmlAlias = dir.resolve("other-alias.pdf");
        Files.writeString(other, "KEEP XML"); Files.deleteIfExists(xmlAlias);
        Files.createSymbolicLink(xmlAlias, other);
        try { failure(run("Main", xml.toString(), "--pdf", xmlAlias.toString())); }
        finally { Files.delete(xmlAlias); }
        check(Files.readString(other).equals("KEEP XML"), "Unrelated XML modified");
        Path alias = dir.resolve("directory-alias"); Files.deleteIfExists(alias); Files.createSymbolicLink(alias, dir);
        try {
            failure(run("Main", xml.toString(), "--text", dir.resolve("new.txt").toString(), "--pdf", alias.resolve("new.txt").toString()));
        } finally { Files.delete(alias); }
        check(Arrays.equals(original, Files.readAllBytes(xml)), "Authoritative XML was modified");
        // A PDF failure must not leave the text representation partly updated.
        Path bad = dir.resolve("invalid.xml");
        Files.writeString(bad, "<definitions>");
        Files.writeString(text, "KEEP"); Files.writeString(pdf, "KEEP PDF");
        failure(run("Main", bad.toString(), "--text", text.toString(), "--pdf", pdf.toString()));
        check(Files.readString(text).equals("KEEP") && Files.readString(pdf).equals("KEEP PDF"), "Generation failure changed outputs");
        success(run("launchers.GlobalFinancialSystemPdfLauncher"));
        check(Files.size(root.resolve("target/global-financial-system.pdf")) > 0, "PDF launcher did not generate");
    }

    private static void unicode() throws Exception {
        Path input = directory.resolve("unicode.xml"), output = directory.resolve("unicode.pdf");
        // A supplementary character straddled the old 150-char UTF-16 wrapping boundary.
        String documentation = "界".repeat(149) + "😀" + "界".repeat(150);
        Files.writeString(input, "<definitions xmlns=\"" + BpmnElementType.NAMESPACE
                + "\" targetNamespace=\"urn:test\"><process id=\"p\" name=\"Unicode layout\">"
                + "<documentation>" + documentation + "</documentation>"
                + "<task id=\"t\" name=\"" + "界".repeat(25) + "\"/></process></definitions>");
        var model = new BpmnParser().parse(input);
        Files.write(output, new PdfGenerator().generate(model));
        success(run("Main", input.toString(), "--text", directory.resolve("unicode.txt").toString(), "--pdf", output.toString()));
        check(Files.readString(directory.resolve("unicode.txt")).equals(new TextualGenerator().generate(model)),
                "Unicode PDF changed UTF-8 printout");
        String data = new String(Files.readAllBytes(output), WIN_ANSI);
        check(data.contains("[U+1F600]") && !data.contains("[U+D83D]") && !data.contains("[U+DE00]"),
                "Supplementary fallback was split into surrogate halves");
        var rows = Pattern.compile("BT /F2 11 Tf 100 Tz 40 \\d+ Td \\(([^)]*)\\) Tj").matcher(data);
        StringBuilder all = new StringBuilder();
        int count = 0;
        while (rows.find()) {
            String row = rows.group(1);
            // PDF standard Courier advance is 600/1000 em. Page has 40pt side margins.
            check(row.length() * 6.6 <= 1110, "Fallback documentation exceeds physical page width");
            check(row.matches("(?:\\[U\\+[0-9A-F]{4,6}\\])*"), "Fallback notation split across lines");
            all.append(row); count++;
        }
        check(count > 2, "Fallback documentation did not wrap");
        check(all.toString().equals("[U+754C]".repeat(149) + "[U+1F600]" + "[U+754C]".repeat(150)),
                "Fallback documentation lost or altered content");
        structure(Files.readAllBytes(output));
    }
    private static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static List<String> decode(byte[] bytes) {
        var rows = new ArrayList<String>();
        var text = Pattern.compile("\\(((?:\\\\.|[^\\\\)])*)\\) Tj", Pattern.DOTALL)
                .matcher(new String(bytes, WIN_ANSI));
        while (text.find()) {
            String encoded = text.group(1);
            var decoded = new StringBuilder();
            for (int i = 0; i < encoded.length(); i++) {
                char c = encoded.charAt(i);
                if (c == '\\' && i + 1 < encoded.length()) c = encoded.charAt(++i);
                decoded.append(c);
            }
            rows.add(decoded.toString());
        }
        return rows;
    }

    private static String bodyContent(byte[] bytes) {
        var content = new StringBuilder();
        var streams = Pattern.compile("stream\\n(.*?)endstream", Pattern.DOTALL).matcher(new String(bytes, WIN_ANSI));
        while (streams.find()) {
            var rows = decode(streams.group(1).getBytes(WIN_ANSI));
            // Four fixed page-header/footer strings interrupt continued reference text.
            for (int i = 4; i < rows.size(); i++) content.append(rows.get(i));
        }
        return content.toString();
    }

    private static void contains(String content, String value, String label) {
        check(content.replaceAll("\\s", "").contains(value.replaceAll("\\s", "")), "Missing PDF " + label + ": " + value);
    }

    private static void knowledge(BaseElement element, String content) {
        contains(content, element.id(), "identifier");
        if (!element.name().isBlank()) contains(content, element.name(), "name");
        for (String doc : element.documentation()) contains(content, doc, "documentation");
        for (String question : element.openQuestions()) contains(content, question, "question");
        if (element instanceof SequenceFlow flow) {
            contains(content, "Source: " + flow.source().id() + " | Target: " + flow.target().id(), "flow endpoints");
            contains(content, flow.condition().map(c -> "Condition: " + c).orElse("Condition: (absent)"), "condition");
        }
        if (element instanceof Gateway gateway)
            contains(content, "Gateway direction: " + gateway.direction().xmlName, "direction");
        if (element instanceof FlowElementsContainer scope) {
            for (var set : scope.laneSets()) {
                contains(content, "Lane set: " + set.id(), "lane set");
                for (var lane : set.lanes()) {
                    knowledge(lane, content);
                    for (var node : lane.flowNodeRefs()) contains(content, "Lane member: " + node.id(), "lane member");
                }
            }
            for (var child : scope.flowElements()) knowledge(child, content);
        }
    }

    private static ProcessModel apiModel(String root, String title) {
        var task = new Task("t", "Café (credit) \\ account", List.of("@literal note", "Column    Value\nCash      100"), List.of("What remains?"));
        var flow = new SequenceFlow("self", "Again", List.of(), List.of("Why repeat?"), task, task, Optional.of("if known"));
        var empty = new SubProcess("empty", "Undefined", List.of("Subprocess notes"), List.of("Who defines this?"), List.of(), List.of());
        var emptyCondition = new SequenceFlow("emptyCondition", "Empty condition", List.of(), List.of(), task, empty, Optional.of(""));
        var absentCondition = new SequenceFlow("absentCondition", "Absent condition", List.of(), List.of(), empty, task, Optional.empty());
        var process = new ProcessModel.Process(root, title, List.of("Root notes"), List.of("Root question?"),
                List.of(task, flow, empty, emptyCondition, absentCondition), List.of(new LaneSet("ls", List.of(new Lane("lane", "Owner", List.of(task))))));
        return new ProcessModel("", "urn:api", process);
    }

    private static void directApi() {
        var model = apiModel("root", "API model");
        byte[] bytes = new PdfGenerator().generate(model);
        structure(bytes);
        var rows = decode(bytes);
        check(rows.contains("@literal note"), "Authored @ interpreted as a heading");
        check(rows.contains("Column    Value") && rows.contains("Cash      100"), "Table spacing lost");
        check(rows.contains("Undefined subprocess"), "Undefined subprocess page missing");
        check(rows.contains("FROM") && rows.contains("NEXT"), "Arrow-free flow references missing");
        check(rows.contains("Open subprocess"), "Subprocess navigation missing");
        check(rows.contains("Condition: ") && rows.contains("Condition: (absent)") && rows.contains("Condition: if known"),
                "Empty, absent and nonempty conditions were conflated");
        knowledge(model.process(), bodyContent(bytes));
        check(new TextualGenerator().generate(model).contains("@literal note"), "Shared model lost knowledge");
    }

    private static void isolation() throws Exception {
        var pdf = new PdfGenerator();
        var first = apiModel("first", "First document");
        var second = new ProcessModel("", "urn:empty", new ProcessModel.Process("second", "Second document",
                List.of(), List.of(), List.of(), List.of()));
        byte[] expectedFirst = pdf.generate(first), expectedSecond = pdf.generate(second);
        check(Arrays.equals(expectedFirst, pdf.generate(first)), "Sequential renderer reuse");
        try { pdf.generate(null); throw new AssertionError("Null model accepted"); }
        catch (NullPointerException expected) { check(true, "Null model rejected"); }
        check(Arrays.equals(expectedSecond, pdf.generate(second)), "Failed call contaminated later output");
        check(!String.join("", decode(expectedSecond)).contains("First document"), "Prior model leaked into PDF");
        var executor = Executors.newFixedThreadPool(4);
        try {
            var tasks = new ArrayList<Callable<byte[]>>();
            for (int i = 0; i < 12; i++) {
                var model = i % 2 == 0 ? first : second;
                tasks.add(() -> pdf.generate(model));
            }
            var results = executor.invokeAll(tasks);
            for (int i = 0; i < results.size(); i++)
                check(Arrays.equals(results.get(i).get(), i % 2 == 0 ? expectedFirst : expectedSecond), "Concurrent rendering contaminated output");
        } finally { executor.shutdownNow(); }
    }

}
