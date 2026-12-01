package local.dev.mavenproject7process.tests;

import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import local.dev.mavenproject7process.*;

/** Guided renderer checks: examples, real PDF targets, source protection and fallback layout. */
public final class GuidedPdfChecks {
    private static int checks;
    private static Path root, directory;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void run(Path project) throws Exception {
        root = project;
        directory = root.resolve("target/guided-regression");
        Files.createDirectories(directory);
        int examples = 0;
        try (var files = Files.walk(root.resolve("examples"))) {
            for (Path xml : files.filter(p -> p.toString().endsWith(".xml")).sorted().toList()) {
                var model = new BpmnParser().parse(xml);
                Path output = directory.resolve(xml.getFileName() + ".pdf");
                GuidedPdfGenerator.generate(model, output);
                byte[] first = Files.readAllBytes(output);
                GuidedPdfGenerator.generate(model, output);
                check(Arrays.equals(first, Files.readAllBytes(output)), "Non-deterministic guided PDF: " + xml);
                structure(first);
                examples++;
            }
        }
        check(examples == 18, "Guided example inventory");
        cli();
        unicode();
        System.out.println("PASS guided PDF regression: " + checks + " checks; " + examples
                + " examples, deterministic bytes, PDF targets, CLI overwrite protection and Unicode fallback layout");
    }

    private static void structure(byte[] bytes) {
        String data = new String(bytes, WIN_ANSI);
        check(data.startsWith("%PDF-1.4\n") && data.endsWith("%%EOF\n"), "Guided PDF framing");
        var start = Pattern.compile("startxref\\n(\\d+)\\n%%EOF").matcher(data);
        check(start.find(), "Guided xref missing");
        int offset = Integer.parseInt(start.group(1));
        check(data.startsWith("xref\n", offset), "Guided xref offset");
        String[] xref = data.substring(offset).split("\n");
        int objects = Integer.parseInt(xref[1].split(" ")[1]);
        for (int i = 1; i < objects; i++) {
            int position = Integer.parseInt(xref[i + 2].substring(0, 10));
            check(data.startsWith(i + " 0 obj\n", position), "Guided object offset: " + i);
        }
        Set<String> pages = new HashSet<>();
        var page = Pattern.compile("(?m)^(\\d+) 0 obj\\n<< /Type /Page /Parent").matcher(data);
        while (page.find()) pages.add(page.group(1));
        check(!pages.isEmpty(), "No guided pages");
        var destination = Pattern.compile("/Dest \\[(\\d+) 0 R /XYZ").matcher(data);
        while (destination.find()) check(pages.contains(destination.group(1)), "Guided link targets a non-page object");
    }

    private record Run(int status, String out, String err) { }
    private static Run run(String... args) throws Exception {
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-cp");
        command.add(root.resolve("target/classes").toString());
        command.add("local.dev.mavenproject7process.GuidedPdfMain");
        command.addAll(List.of(args));
        Path out = directory.resolve("stdout.log"), err = directory.resolve("stderr.log");
        Process process = new ProcessBuilder(command).directory(root.toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        return new Run(process.waitFor(), Files.readString(out), Files.readString(err));
    }
    private static void rejected(String... args) throws Exception {
        Run result = run(args);
        check(result.status() != 0 && result.out().isEmpty() && result.err().startsWith("ERROR:"),
                "Guided CLI should reject " + Arrays.toString(args) + ": " + result);
    }
    private static void cli() throws Exception {
        Path source = directory.resolve("source.xml"), output = directory.resolve("output.pdf");
        Files.copy(root.resolve("examples/references/reference-001/001-order-intake.xml"),
                source, StandardCopyOption.REPLACE_EXISTING);
        byte[] original = Files.readAllBytes(source);
        Run success = run(source.toString(), output.toString());
        check(success.status() == 0 && success.out().isEmpty() && success.err().isEmpty(), "Guided CLI success");
        structure(Files.readAllBytes(output));
        rejected();
        rejected(source.toString());
        rejected(source.toString(), source.toString());
        rejected(source.toString(), directory.resolve("other.XML").toString());
        rejected(source.toString(), directory.resolve("other.bpmn").toString());
        rejected(source.toString(), directory.resolve("other.bpmn2").toString());
        rejected(source.toString(), directory.toString());
        rejected(source.toString(), directory.resolve("missing/out.pdf").toString());
        Path symlink = directory.resolve("alias.pdf"), hardlink = directory.resolve("hardlink.pdf");
        Files.deleteIfExists(symlink); Files.deleteIfExists(hardlink);
        Files.createSymbolicLink(symlink, source); Files.createLink(hardlink, source);
        try {
            rejected(source.toString(), symlink.toString());
            rejected(source.toString(), hardlink.toString());
        } finally { Files.delete(symlink); Files.delete(hardlink); }
        Path other = directory.resolve("other.XML"), alias = directory.resolve("other-alias.pdf");
        Files.writeString(other, "KEEP XML");
        Files.deleteIfExists(alias); Files.createSymbolicLink(alias, other);
        try { rejected(source.toString(), alias.toString()); }
        finally { Files.delete(alias); }
        check(Files.readString(other).equals("KEEP XML"), "Unrelated XML modified");
        check(Arrays.equals(original, Files.readAllBytes(source)), "Guided CLI modified source XML");
        Path invalid = directory.resolve("invalid.xml");
        Files.writeString(invalid, "<invalid>"); Files.writeString(output, "KEEP PDF");
        rejected(invalid.toString(), output.toString());
        check(Files.readString(output).equals("KEEP PDF"), "Parse failure changed existing output");
    }

    private static void unicode() throws Exception {
        Path input = directory.resolve("unicode.xml"), output = directory.resolve("unicode.pdf");
        // A supplementary character straddled the old 150-char UTF-16 wrapping boundary.
        String documentation = "界".repeat(149) + "😀" + "界".repeat(150);
        Files.writeString(input, "<definitions xmlns=\"" + BpmnElementType.NAMESPACE
                + "\" targetNamespace=\"urn:test\"><process id=\"p\" name=\"Unicode layout\">"
                + "<documentation>" + documentation + "</documentation>"
                + "<task id=\"t\" name=\"" + "界".repeat(25) + "\"/></process></definitions>");
        GuidedPdfGenerator.generate(new BpmnParser().parse(input), output);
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
}
