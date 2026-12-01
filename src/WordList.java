import java.util.Set;

public class WordList {
    public WordList(String filename) {}
    public boolean isValid(String word) { return false; }
    /**
 * Returns a read-only set of all dictionary words.
 *
 * @return all valid dictionary words
 */
    public Set<String> getWords() {
        return java.util.Collections.unmodifiableSet(words);
    }
}
