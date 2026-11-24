package routes.read;

/**
 * A refusal of an input file (docs/FORMAT.md section 4): the file's name inside the case folder, the line number
 * counted from 1 with comments and blank lines included, or 0 for a refusal about the whole file, and the message.
 */
public final class InputException extends RuntimeException {

    private final String file;
    private final int line;

    public InputException(String file, int line, String message) {
        super(message);
        this.file = file;
        this.line = line;
    }

    public String file() {
        return file;
    }

    public int line() {
        return line;
    }
}
