package routes.read;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The line rules both readers share (docs/FORMAT.md section 1). The file must be a regular file that is not a
 * symbolic link and holds at most 1,048,576 bytes. Each line must be strict UTF-8 of at most 400 characters, all
 * printable ASCII. Comment and blank lines are skipped, and every other line is split on single spaces.
 */
final class LineSource {

    static final int MAX_BYTES = 1_048_576;
    static final int MAX_LINE = 400;

    private LineSource() {
    }

    /** The content lines of the file in file order, each with its line number. There is always at least one. */
    static List<InputLine> read(Path path) {
        String file = String.valueOf(path.getFileName());
        byte[] bytes = bytes(path, file);
        List<InputLine> lines = new ArrayList<>();
        int number = 1;
        int start = 0;
        for (int i = 0; i <= bytes.length; i++) {
            if (i < bytes.length && bytes[i] != '\n') {
                continue;
            }
            // A CR right before the LF belongs to the line ending; any other CR is refused as a control character.
            int end = i < bytes.length && i > start && bytes[i - 1] == '\r' ? i - 1 : i;
            String text = text(file, number, bytes, start, end);
            if (!text.startsWith("#") && !text.isBlank()) {
                lines.add(new InputLine(file, number, tokens(file, number, text)));
            }
            number++;
            start = i + 1;
        }
        if (lines.isEmpty()) {
            throw new InputException(file, 0, "no line that is not a comment or blank");
        }
        return lines;
    }

    /** The whole file, read only after the checks that need no reading: a regular file, no link, not too large. */
    private static byte[] bytes(Path path, String file) {
        if (Files.isSymbolicLink(path)) {
            throw new InputException(file, 0, "a symbolic link is not followed");
        }
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            String why = Files.exists(path, LinkOption.NOFOLLOW_LINKS) ? "not a regular file" : "no such file";
            throw new InputException(file, 0, why);
        }
        try {
            if (Files.size(path) > MAX_BYTES) {
                throw tooLarge(file);
            }
            // Reading at most one byte past the limit also catches a file that grew after the size check.
            try (InputStream in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
                byte[] bytes = in.readNBytes(MAX_BYTES + 1);
                if (bytes.length > MAX_BYTES) {
                    throw tooLarge(file);
                }
                return bytes;
            }
        } catch (IOException e) {
            throw new InputException(file, 0, "the file cannot be read");
        }
    }

    private static InputException tooLarge(String file) {
        return new InputException(file, 0, "larger than " + MAX_BYTES + " bytes");
    }

    /** One line, decoded as strict UTF-8, refused when it is too long or holds a character outside 32 to 126. */
    private static String text(String file, int number, byte[] bytes, int start, int end) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes, start, end - start)).toString();
        } catch (CharacterCodingException e) {
            throw new InputException(file, number, "not valid UTF-8");
        }
        if (text.length() > MAX_LINE) {
            throw new InputException(file, number, "line longer than " + MAX_LINE + " characters");
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < ' ' || c > '~') {
                throw new InputException(file, number, "character code " + (int) c + " at column " + (i + 1)
                        + " is not printable ASCII");
            }
        }
        return text;
    }

    private static List<String> tokens(String file, int number, String text) {
        if (text.startsWith(" ") || text.endsWith(" ") || text.contains("  ")) {
            throw new InputException(file, number, "words must be separated by single spaces, with none at the"
                    + " start or end of the line");
        }
        return List.of(text.split(" "));
    }
}
