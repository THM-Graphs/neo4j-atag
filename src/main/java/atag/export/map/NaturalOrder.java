package atag.export.map;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Compares strings with their runs of digits read as numbers, so that {@code B2} precedes {@code B10}. */
class NaturalOrder implements Comparator<String> {

    private static final Pattern CHUNK = Pattern.compile("\\d+|\\D+");

    @Override
    public int compare(String left, String right) {
        var leftChunks = CHUNK.matcher(left).results().map(MatchResult::group).toList();
        var rightChunks = CHUNK.matcher(right).results().map(MatchResult::group).toList();
        for (int i = 0; i < Math.min(leftChunks.size(), rightChunks.size()); i++) {
            int result = compareChunks(leftChunks.get(i), rightChunks.get(i));
            if (result != 0) {
                return result;
            }
        }
        return Integer.compare(leftChunks.size(), rightChunks.size());
    }

    private static int compareChunks(String left, String right) {
        return Character.isDigit(left.charAt(0)) && Character.isDigit(right.charAt(0))
                ? new BigInteger(left).compareTo(new BigInteger(right))
                : left.compareTo(right);
    }
}
