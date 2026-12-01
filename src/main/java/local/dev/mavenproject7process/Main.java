package local.dev.mavenproject7process;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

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
            if (options.text() != null) OutputFiles.write(options.text(), text);
            if (options.pdf() != null) OutputFiles.write(options.pdf(), pdf);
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

    private static void validateOutputs(Options options) throws IOException {
        for (Path output : new Path[]{options.text(), options.pdf()}) {
            if (output != null) OutputFiles.validate(options.input(), output);
        }
        if (options.text() != null && options.pdf() != null && OutputFiles.same(options.text(), options.pdf()))
            throw new IllegalArgumentException("Text and PDF outputs must have different paths");
    }
}
