package routes.report;

import java.util.List;
import routes.addr.Ipv4Prefix;
import routes.model.Match;
import routes.reconcile.DisagreementRange;

/**
 * The grid of spec section 10.1: the title line, then a header and one entry per disagreement range, or one line when
 * there is no range. Entry line 1 is the range, the kernel cell and the table cell in three columns; entry line 2 is
 * the why text, indented to the kernel column. No line ends in a space.
 */
public final class GridPrinter {

    /** The widest entry line 1 that is kept whole. */
    static final int WIDTH = 100;

    private GridPrinter() {
    }

    /** The grid for one case. Every line ends with a line feed. */
    public static String grid(String caseName, List<DisagreementRange> ranges) {
        StringBuilder out = new StringBuilder(caseName);
        out.append(": where the kernel and the switch table send traffic differently\n");
        if (ranges.isEmpty()) {
            return out.append("every address goes the same way on both sides\n").toString();
        }
        // Each column is as wide as its longest text, and at least its label, plus 2.
        int addressWidth = "addresses".length();
        int kernelWidth = "kernel sends it".length();
        for (DisagreementRange range : ranges) {
            addressWidth = Math.max(addressWidth, rangeText(range).length());
            kernelWidth = Math.max(kernelWidth, cell(range.kernel()).length());
        }
        addressWidth += 2;
        kernelWidth += 2;
        String indent = " ".repeat(addressWidth);
        out.append(pad("addresses", addressWidth)).append(pad("kernel sends it", kernelWidth));
        out.append("table sends it\n");
        for (DisagreementRange range : ranges) {
            String start = pad(rangeText(range), addressWidth);
            String kernel = cell(range.kernel());
            String table = cell(range.table());
            String line = start + pad(kernel, kernelWidth) + table;
            if (line.length() > WIDTH) {
                // The fallback: the table cell moves to a line of its own, indented to the kernel column.
                line = start + kernel + "\n" + indent + table;
            }
            out.append(line).append('\n').append(indent).append(range.why()).append('\n');
        }
        return out.toString();
    }

    /**
     * The range written as a prefix when its addresses are those of one prefix, in either input or not, and as
     * first-last otherwise (docs/MODEL.md section 6.3). A prefix of a given length holds 2^(32 - length) addresses
     * and starts at a multiple of that number.
     */
    static String rangeText(DisagreementRange range) {
        long first = range.first().value();
        long size = range.last().value() - first + 1;
        for (int length = 0; length <= 32; length++) {
            long prefixSize = 1L << (32 - length);
            if (size == prefixSize && first % prefixSize == 0) {
                return new Ipv4Prefix(range.first(), length).toString();
            }
        }
        return range.first() + "-" + range.last();
    }

    /**
     * Answer.show() and the matched prefix length, such as "drop (/24)". When no prefix matched, the answer is none,
     * whose show() is "no route", and no length follows.
     */
    static String cell(Match match) {
        return match.answer().show() + match.prefix().map(prefix -> " (/" + prefix.length() + ")").orElse("");
    }

    /** The text followed by spaces up to the width. */
    static String pad(String text, int width) {
        return text + " ".repeat(width - text.length());
    }
}
