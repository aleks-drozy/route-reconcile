package routes.model;

import java.util.Optional;
import routes.addr.Ipv4Prefix;

/** The matched prefix, if any, and the answer it gives. The answer is none when, and only when, no prefix matched. */
public record Match(Optional<Ipv4Prefix> prefix, Answer answer) {

    public Match {
        if (prefix.isEmpty() != (answer instanceof Answer.NoRoute)) {
            throw new IllegalArgumentException("a match has the answer none only when no prefix matched: " + prefix
                    + " " + answer.describe());
        }
    }
}
