package local.dev.mavenproject7process;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;

/** Shared output protection and atomic replacement for the command-line adapters. */
final class OutputFiles {
    private OutputFiles() { }

    static boolean same(Path first, Path second) throws IOException {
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

    static void validate(Path input, Path output) throws IOException {
        if (same(input, output) || xmlName(output)
                || Files.exists(output) && xmlName(output.toRealPath()))
            throw new IllegalArgumentException("Refusing to overwrite BPMN/XML knowledge: " + output);
        if (Files.exists(output) && !Files.isRegularFile(output))
            throw new IllegalArgumentException("Output is not a regular file: " + output);
        if (!Files.isDirectory(output.toAbsolutePath().getParent()))
            throw new IllegalArgumentException("Output directory does not exist: " + output);
    }

    static void write(Path destination, byte[] bytes) throws IOException {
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
