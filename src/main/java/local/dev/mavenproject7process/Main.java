package local.dev.mavenproject7process;

import java.nio.file.Path;

/** Command-line adapter. Diagnostics are separate from the permanent UTF-8 printout. */
public final class Main {
    public static void main(String[] args) {
        try {
            if (args.length > 1)
                throw new IllegalArgumentException("Usage: java -jar bpmn-process-understanding.jar [BPMN XML file]");
            Path input = Path.of(args.length == 0
                ? "examples/references/reference-001/001-order-intake.xml" : args[0]);
            if (args.length == 0) {
                System.err.println("No BPMN XML file supplied; using example: " + input);
            }
            var model = new BpmnParser().parse(input);
            System.out.write(new TextualGenerator().generate(model).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            System.exit(1);
        }
    }
}
