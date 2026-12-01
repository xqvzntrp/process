package local.dev.mavenproject7process;

import java.nio.file.Path;

/** Command-line adapter for the experimental guided renderer. */
public final class GuidedPdfMain {
    public static void main(String[] args) {
        try {
            if (args.length != 2)
                throw new IllegalArgumentException("Usage: GuidedPdfMain input.xml output.pdf");
            Path input = Path.of(args[0]), output = Path.of(args[1]);
            OutputFiles.validate(input, output);
            GuidedPdfGenerator.generate(new BpmnParser().parse(input), output);
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            System.exit(1);
        }
    }
}
