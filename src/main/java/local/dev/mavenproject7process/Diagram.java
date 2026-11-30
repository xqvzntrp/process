package local.dev.mavenproject7process;

/** Compatibility adapter for the former viewer's two-argument PDF invocation. */
public final class Diagram {
    private Diagram() { }
    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("ERROR: Usage: java -cp target/classes local.dev.mavenproject7process.Diagram input.xml output.pdf");
            System.exit(1);
        }
        Main.main(new String[]{args[0], "--pdf", args[1]});
    }
}
