import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

/**
 * WordShift is a small word transformation game.
 * <p>
 * The player starts from a given word and tries to reach a target word of the same length (4-7).
 * Each counted guess must:
 * <ul>
 *   <li>be alphabetic</li>
 *   <li>be the same length as the puzzle words</li>
 *   <li>differ by exactly one letter from the previous accepted word</li>
 * </ul>
 * The game ends early if the player reaches the target word or types "exit".
 */
public class WordShift {
    private static final String DICTIONARY_FILENAME = "wordlist.txt";

    /** Minimum allowed puzzle word length. */
    public static final int MIN_WORD_LENGTH = 4;

    /** Maximum allowed puzzle word length. */
    public static final int MAX_WORD_LENGTH = 7;

    /** Maximum number of counted guesses. */
    public static final int MAX_GUESSES = 10;

    // Dictionary cache (optional component). If no file is found, we treat all alphabetic words as "valid".
    private static Set<String> DICTIONARY = null;

    /**
     * Runs the WordShift game.
     * @param args Optional command-line arguments:
     *             <ul>
     *               <li><code>help</code> to show usage</li>
     *               <li><code>&lt;start&gt; &lt;end&gt;</code> to set the puzzle words</li>
     *             </ul>
     */
    public static void main(String[] args) {
        // Default puzzle (can be overridden by args or interactive input).
        String startingWord = "TRICK";
        String endingWord = "TREAT";

        // Input from terminal
        Scanner input = new Scanner(System.in);

        // Command line arguments + help
        if (args != null && args.length >= 1) {
            if ("help".equalsIgnoreCase(args[0])) {
                printHelp();
                // Allowed by the spec: show help and continue (we continue by prompting below).
            } else if (args.length >= 2) {
                String candidateStart = normalizeWord(args[0]);
                String candidateEnd = normalizeWord(args[1]);

                if (isAlphabetic(candidateStart) && isAlphabetic(candidateEnd)
                        && isValidPuzzleWords(candidateStart, candidateEnd)) {
                    startingWord = candidateStart;
                    endingWord = candidateEnd;
                } else {
                    System.out.println("Command-line puzzle words were invalid. You'll be prompted to enter them.");
                }
            } else {
                System.out.println("Not enough arguments to set puzzle words. You'll be prompted to enter them.");
            }
        }

        // If puzzle words are not valid (or user asked for help), prompt interactively.
        if (!isValidPuzzleWords(startingWord, endingWord)) {
            String[] puzzle = promptForPuzzleWords(input);
            startingWord = puzzle[0];
            endingWord = puzzle[1];
        }

        // Optional component: check puzzle words against a dictionary (unlimited re-tries).
        while (!isDictionaryWord(startingWord) || !isDictionaryWord(endingWord)) {
            System.out.println("One or both puzzle words are not in the dictionary.");
            String[] puzzle = promptForPuzzleWords(input);
            startingWord = puzzle[0];
            endingWord = puzzle[1];
        }

        String lastWord = startingWord;
        int guessCounter = 0;

        // Optional component: show history of accepted guesses.
        ArrayList<String> history = new ArrayList<>();
        history.add(startingWord);

        boolean userExited = false;
        boolean userWon = false;

        System.out.println("Welcome to WordShift!");
        System.out.println("Start: " + startingWord + "   Target: " + endingWord);
        System.out.println("Type 'exit' at any time to quit.\n");


        while (guessCounter < MAX_GUESSES) {

            // Output: show game state each loop
            System.out.println("Current word: " + lastWord);
            System.out.println("Progress:     " + progressMask(lastWord, endingWord));
            System.out.println("Guesses left: " + (MAX_GUESSES - guessCounter));

            // Optional component: show history
            System.out.println("History:      " + String.join(" -> ", history));

            System.out.print("Enter next word: ");
            String rawGuess = input.nextLine();

            // Input 3: Manage input with surrounding spaces + case-insensitive
            String guess = normalizeWord(rawGuess);

            // Logic 2: End on 'exit' (case-insensitive), without counting as a guess
            if ("EXIT".equalsIgnoreCase(guess)) {
                userExited = true;
                break;
            }

            // Input 4: Ignore guessing current word
            // Re-guessing the current word is ignored so it doesn't waste a guess.
            if (guess.equalsIgnoreCase(lastWord)) {
                System.out.println("(Ignored) You already are on that word.\n");
                continue;
            }
            // Wrong-length guesses are ignored (do not count as attempts) per assignment instructions.
            // Input 4: Ignore wrong length guesses (do not count as attempts)
            if (guess.length() != startingWord.length()) {
                System.out.println("(Ignored) Your guess must be length " + startingWord.length() + ".\n");
                continue;
            }

            // Count this as an attempt from here onward.
            guessCounter++;

            // Input 1: alphabetic check
            if (!isAlphabetic(guess)) {
                System.out.println("Invalid guess: letters only (A-Z).\n");
                continue;
            }

            /**
             * Checks whether two words differ by exactly one character (case-insensitive).
             * This is used to enforce the "one letter per turn" rule.
             */

            // Input 2: exactly one letter different from last accepted word
            if (!isOneDifferent(lastWord, guess)) {
                System.out.println("Invalid guess: change exactly one letter from " + lastWord + ".\n");
                continue;
            }

            // Optional component 4: dictionary check for guesses (unlimited tries, but each invalid guess counts).
            if (!isDictionaryWord(guess)) {
                System.out.println("Invalid guess: not found in dictionary.\n");
                continue;
            }

            // Accept the guess
            lastWord = guess;
            history.add(lastWord);

            // Logic 1: Handle correct guess (end early if found)
            if (lastWord.equalsIgnoreCase(endingWord)) {
                userWon = true;
                break;
            }

            System.out.println();
        }

        // Output 4: End-of-game statement and score
        System.out.println("\n=== Game Over ===");
        System.out.println("Start:  " + startingWord);
        System.out.println("Target: " + endingWord);
        System.out.println("Final:  " + lastWord);

        if (userWon) {
            int guessesUnused = MAX_GUESSES - guessCounter;
            System.out.println("Result: You WIN!");
            System.out.println("Score:  " + guessesUnused + " guesses unused.");
        } else if (userExited) {
            int notMatching = countNotMatching(lastWord, endingWord);
            System.out.println("Result: You exited.");
            System.out.println("Score:  " + notMatching + " letters not matching the target.");
        } else {
            int notMatching = countNotMatching(lastWord, endingWord);
            System.out.println("Result: Out of guesses.");
            System.out.println("Score:  " + notMatching + " letters not matching the target.");
        }

        input.close();
    }

    /**
     * Prints help text explaining how to run the program with command-line arguments.
     */
    public static void printHelp() {
        System.out.println("Usage:");
        System.out.println("  java WordShift                 (use default puzzle or interactive prompts)");
        System.out.println("  java WordShift help            (show this help)");
        System.out.println("  java WordShift <start> <end>   (set puzzle words; length 4-7 and same length)");
        System.out.println();
        System.out.println("Rules:");
        System.out.println("  - Each counted guess must be alphabetic, same length, and change exactly one letter.");
        System.out.println("  - Wrong-length guesses and re-guessing the current word are ignored.");
        System.out.println("  - Type 'exit' to quit early.\n");
    }

    /**
     * Normalizes a user's word input by trimming and converting to uppercase.
     * @param raw Raw user input
     * @return Normalized word (never null; empty string if raw was null)
     */
    public static String normalizeWord(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toUpperCase();
    }

    /**
     * Prompts the user for a valid starting and ending word interactively.
     * This method keeps asking until the user enters valid puzzle words.
     * @param input Scanner to read from standard input
     * @return A two-element array: [startingWord, endingWord]
     */
    public static String[] promptForPuzzleWords(Scanner input) {
        while (true) {
            System.out.print("Enter a START word (length " + MIN_WORD_LENGTH + "-" + MAX_WORD_LENGTH + "): ");
            String start = normalizeWord(input.nextLine());

            System.out.print("Enter an END word (same length as start): ");
            String end = normalizeWord(input.nextLine());

            if (!isAlphabetic(start) || !isAlphabetic(end)) {
                System.out.println("Both words must contain letters only.\n");
                continue;
            }

            if (!isValidPuzzleWords(start, end)) {
                System.out.println("Words must be length " + MIN_WORD_LENGTH + "-" + MAX_WORD_LENGTH
                        + " and the same length.\n");
                continue;
            }

            return new String[]{start, end};
        }
    }

    /**
     * Creates a string that indicates which letters do NOT yet match the final word.
     * Matching letters are shown; non-matching letters are replaced with '_'.
     * @param current Current accepted word
     * @param target Target word
     * @return A mask string like "T R _ _ T" (without spaces)
     */
    public static String progressMask(String current, String target) {
        StringBuilder sb = new StringBuilder();
        int len = Math.min(current.length(), target.length());
        for (int i = 0; i < len; i++) {
            if (Character.toUpperCase(current.charAt(i)) == Character.toUpperCase(target.charAt(i))) {
                sb.append(Character.toUpperCase(target.charAt(i)));
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }

    /**
     * Counts the number of positions where current differs from target (ignoring case).
     * @param current Current word
     * @param target Target word
     * @return Number of non-matching positions
     */
    public static int countNotMatching(String current, String target) {
        int len = Math.min(current.length(), target.length());
        int count = 0;
        for (int i = 0; i < len; i++) {
            if (Character.toUpperCase(current.charAt(i)) != Character.toUpperCase(target.charAt(i))) {
                count++;
            }
        }
        // If lengths differ (shouldn't for valid puzzles), count extras as not matching.
        count += Math.abs(current.length() - target.length());
        return count;
    }

    /**
     * Checks whether a word contains only alphabetic characters (A-Z), and is not empty.
     * @param word Word to check
     * @return true if every character is a letter A-Z/a-z and the word is non-empty
     */
    public static boolean isAlphabetic(String word) {
        if (word == null || word.length() == 0) {
            return false;
        }
        for (int i = 0; i < word.length(); i++) {
            if (!Character.isLetter(word.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks whether two words differ by exactly one character (case-insensitive).
     * This enforces the "change one letter each turn" rule.
     * @param word1 First word
     * @param word2 Second word
     * @return true if same length and exactly one position differs; false otherwise
     */

    public static boolean isOneDifferent(String word1, String word2) {
        if (word1 == null || word2 == null) {
            return false;
        }
        if (word1.length() != word2.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < word1.length(); i++) {
            char a = Character.toUpperCase(word1.charAt(i));
            char b = Character.toUpperCase(word2.charAt(i));
            if (a != b) {
                diff++;
                if (diff > 1) {
                    return false;
                }
            }
        }
        return diff == 1;
    }

    /**
     * Validates the puzzle words (start and end):
     * <ul>
     *   <li>both lengths are between MIN_WORD_LENGTH and MAX_WORD_LENGTH</li>
     *   <li>both words have the same length</li>
     * </ul>
     * (Alphabetic-ness is checked elsewhere, so this focuses on lengths.)
     * @param startingWord Starting word
     * @param endingWord Ending word
     * @return true if the two words are valid puzzle words; false otherwise
     */
    public static boolean isValidPuzzleWords(String startingWord, String endingWord) {
        if (startingWord == null || endingWord == null) {
            return false;
        }
        int len1 = startingWord.length();
        int len2 = endingWord.length();
        if (len1 < MIN_WORD_LENGTH || len1 > MAX_WORD_LENGTH) {
            return false;
        }
        if (len2 < MIN_WORD_LENGTH || len2 > MAX_WORD_LENGTH) {
            return false;
        }
        return len1 == len2;
    }

    /**
     * Checks if a word is in a dictionary loaded from a file (ignore case).
     * <p>
     * Optional component: If a file named "wordlist.txt" exists in the current working directory,
     * this method loads it once and uses it as a dictionary (one word per line).
     * If the file is missing/unreadable, this method returns true so the base game still works.
     *
     * @param word The word to look up
     * @return true if found in dictionary (ignores case), or if no dictionary is available
     */
    public static boolean isDictionaryWord(String word) {
        if (word == null) {
            return false;
        }

        // Lazy-load dictionary
        if (DICTIONARY == null) {
            DICTIONARY = tryLoadDictionary("wordlist.txt");
        }

        // If we couldn't load a dictionary file, treat all alphabetic words as allowed.
        if (DICTIONARY.isEmpty()) {
            return true;
        }

        return DICTIONARY.contains(word.trim().toUpperCase());
    }

    /**
     * Attempts to load a dictionary file into a Set.
     * @param filename File name in the working directory
     * @return Set of uppercase words; empty set if file cannot be loaded
     */
    public static Set<String> tryLoadDictionary(String filename) {
        Set<String> words = new HashSet<>();
        File f = new File(filename);
        if (!f.exists() || !f.isFile()) {
            return words; // empty = dictionary not available
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String w = line.trim();
                if (w.length() > 0 && isAlphabetic(w)) {
                    words.add(w.toUpperCase());
                }
            }
        } catch (IOException e) {
            // If dictionary can't be loaded, keep it empty and allow all words.
            return new HashSet<>();
        }
        return words;
    }
}
