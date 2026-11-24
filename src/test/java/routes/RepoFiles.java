package routes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** File helpers shared by the hygiene tests. Tests run from the repo root, so relative paths start there. */
final class RepoFiles {

    private RepoFiles() {
    }

    /** Sorted regular files at or under the path whose names end with one of the suffixes; none if it is missing. */
    static List<Path> under(Path path, String... suffixes) throws IOException {
        if (!Files.exists(path)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(path)) {
            return walk.filter(Files::isRegularFile).filter(p -> endsWithAny(p, suffixes)).sorted().toList();
        }
    }

    /** The path from the root to the file, with forward slashes on every operating system. */
    static String shown(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    /** The offset of the first byte at or above 128, or -1. Java bytes are signed, so those bytes are negative. */
    static int firstNonAscii(byte[] bytes) {
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] < 0) {
                return i;
            }
        }
        return -1;
    }

    /** Compared in any case, so a file named NOTES.MD is not missed. */
    private static boolean endsWithAny(Path file, String[] suffixes) {
        for (String suffix : suffixes) {
            if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(suffix.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
