package local.dev.mavenproject7process;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;

/** Command-line adapter. One parse supplies every requested representation. */
public final class Main {
    private static final String USAGE = "Usage: java -cp target/classes local.dev.mavenproject7process.Main"
            + " [BPMN XML file] [--text output.txt] [--pdf output.pdf]";

    public static void main(String[] args) {
        try {
            var options = options(args);
            validateOutputs(options);
            var model = new BpmnParser().parse(options.input());
            boolean stdout = options.text() == null && options.pdf() == null;
            // Finish both representations before writing either destination.
            byte[] text = stdout || options.text() != null
                    ? new TextualGenerator().generate(model).getBytes(StandardCharsets.UTF_8) : null;
            byte[] pdf = options.pdf() != null ? new PdfGenerator().generate(model) : null;
            if (options.text() != null) write(options.text(), text);
            if (options.pdf() != null) write(options.pdf(), pdf);
            if (stdout) System.out.write(text);
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            System.exit(1);
        }
    }

    private record Options(Path input, Path text, Path pdf) { }

    private static Options options(String[] args) {
        Path input = Path.of(args.length == 0
                ? "examples/references/reference-001/001-order-intake.xml" : args[0]);
        if (args.length == 0) System.err.println("No BPMN XML file supplied; using example: " + input);
        if (args.length > 0 && (args[0].startsWith("--") || args.length % 2 == 0))
            throw new IllegalArgumentException(USAGE);
        Path text = null, pdf = null;
        for (int i = 1; i < args.length; i += 2) {
            if (args[i + 1].startsWith("--")) throw new IllegalArgumentException(USAGE);
            switch (args[i]) {
                case "--text" -> {
                    if (text != null) throw new IllegalArgumentException("Duplicate --text option. " + USAGE);
                    text = Path.of(args[i + 1]);
                }
                case "--pdf" -> {
                    if (pdf != null) throw new IllegalArgumentException("Duplicate --pdf option. " + USAGE);
                    pdf = Path.of(args[i + 1]);
                }
                default -> throw new IllegalArgumentException("Unknown option: " + args[i] + ". " + USAGE);
            }
        }
        return new Options(input, text, pdf);
    }

    private static boolean same(Path first, Path second) throws IOException {
        return canonical(first).equals(canonical(second))
                || Files.exists(first) && Files.exists(second) && Files.isSameFile(first, second);
    }

    private static Path canonical(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        return Files.exists(absolute) ? absolute.toRealPath()
                : absolute.getParent().toRealPath().resolve(absolute.getFileName());
    }

    private static boolean xmlName(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".xml") || name.endsWith(".bpmn") || name.endsWith(".bpmn2");
    }

    private static void validateOutputs(Options options) throws IOException {
        for (Path output : new Path[]{options.text(), options.pdf()}) {
            if (output == null) continue;
            if (same(options.input(), output) || xmlName(output)
                    || Files.exists(output) && xmlName(output.toRealPath()))
                throw new IllegalArgumentException("Refusing to overwrite BPMN/XML knowledge: " + output);
            if (Files.exists(output) && !Files.isRegularFile(output))
                throw new IllegalArgumentException("Output is not a regular file: " + output);
            if (!Files.isDirectory(output.toAbsolutePath().getParent()))
                throw new IllegalArgumentException("Output directory does not exist: " + output);
        }
        if (options.text() != null && options.pdf() != null && same(options.text(), options.pdf()))
            throw new IllegalArgumentException("Text and PDF outputs must have different paths");
    }

    private static void write(Path destination, byte[] bytes) throws IOException {
        Path target = destination.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), ".process-", ".tmp");
        try {
            Files.write(temporary, bytes);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
