package Office;
import java.util.*;
import java.io.*;
import java.time.*;
import java.time.format.*;

/**
 * ╔══════════════════════════════════════════════════════════════╗
 *  Typing Speed & Accuracy Analyzer
 *  A console-based Core Java application to evaluate typing
 *  performance: speed (WPM), accuracy (%), and error analysis.
 * ╚══════════════════════════════════════════════════════════════╝
 */
public class TypingAnalyzer {

    // ─────────────────────────────────────────────────────────────
    // PARAGRAPH BANK  (Easy / Medium / Hard)
    // ─────────────────────────────────────────────────────────────
    static final String[][] PARAGRAPHS = {
        // EASY
        {
            "Java is a powerful programming language used for building applications.",
            "The sun rises in the east and sets in the west every single day.",
            "Reading books is a great habit that improves your knowledge and vocabulary."
        },
        // MEDIUM
        {
            "Java supports object-oriented programming and is platform-independent, which makes it very popular among developers worldwide.",
            "Artificial intelligence is transforming industries by enabling machines to learn from data and make intelligent decisions.",
            "Consistent practice and dedication are the two most important factors behind achieving long-term success in any field."
        },
        // HARD
        {
            "The Java Virtual Machine (JVM) interprets compiled bytecode, providing portability across heterogeneous operating systems while managing memory through automatic garbage collection.",
            "Quantum computing leverages the principles of superposition and entanglement to perform computations exponentially faster than classical binary-based processors.",
            "Encapsulation, inheritance, polymorphism, and abstraction are the four fundamental pillars of object-oriented design that promote code reusability and modularity."
        }
    };

    static final String[] DIFFICULTY_LABELS = { "Easy", "Medium", "Hard" };
    static final Random RANDOM = new Random();
    static final Scanner SCANNER = new Scanner(System.in);

    // ─────────────────────────────────────────────────────────────
    // MAIN
    // ─────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        printBanner();
        boolean keepPlaying = true;

        while (keepPlaying) {
            int difficulty = chooseDifficulty();
            String original   = selectParagraph(difficulty);

            displayParagraph(original, difficulty);
            waitForEnter();

            String userInput  = captureInput();

            if (userInput.trim().isEmpty()) {
                printColored("  ⚠  Input was empty. No results to show.\n", "YELLOW");
            } else {
                Result result = analyse(original, userInput);
                displayResults(result, original, userInput);
                offerSave(result, original, userInput, difficulty);
            }

            keepPlaying = askRetry();
        }

        printColored("\n  Thanks for using Typing Analyzer. Keep practising! 🚀\n", "CYAN");
        SCANNER.close();
    }

    // ─────────────────────────────────────────────────────────────
    // DIFFICULTY SELECTION
    // ─────────────────────────────────────────────────────────────
    static int chooseDifficulty() {
        while (true) {
            printSectionHeader("SELECT DIFFICULTY");
            System.out.println("  [1] Easy    – short, simple sentence");
            System.out.println("  [2] Medium  – moderate length & vocabulary");
            System.out.println("  [3] Hard    – complex, technical paragraph");
            System.out.println("  [4] Random  – surprise me!");
            System.out.print("\n  Enter choice (1-4): ");

            String input = SCANNER.nextLine().trim();
            switch (input) {
                case "1": return 0;
                case "2": return 1;
                case "3": return 2;
                case "4": return RANDOM.nextInt(3);
                default:
                    printColored("  ⚠  Invalid choice. Please enter 1, 2, 3, or 4.\n", "YELLOW");
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // PARAGRAPH SELECTION
    // ─────────────────────────────────────────────────────────────
    static String selectParagraph(int difficulty) {
        String[] pool = PARAGRAPHS[difficulty];
        return pool[RANDOM.nextInt(pool.length)];
    }

    // ─────────────────────────────────────────────────────────────
    // DISPLAY PARAGRAPH
    // ─────────────────────────────────────────────────────────────
    static void displayParagraph(String text, int difficulty) {
        System.out.println();
        printSectionHeader("YOUR PARAGRAPH  [" + DIFFICULTY_LABELS[difficulty] + "]");
        System.out.println();

        // Word-wrap at ~70 chars for readability
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder("  ");
        for (String w : words) {
            if (line.length() + w.length() > 72) {
                System.out.println(line);
                line = new StringBuilder("  ");
            }
            line.append(w).append(" ");
        }
        if (line.length() > 2) System.out.println(line);
        System.out.println();
    }

    // ─────────────────────────────────────────────────────────────
    // WAIT FOR ENTER
    // ─────────────────────────────────────────────────────────────
    static void waitForEnter() {
        printColored("  👉  Read the paragraph carefully, then press ENTER to start typing...", "CYAN");
        SCANNER.nextLine(); // consume ENTER
        System.out.println();
        printColored("  ⏱  Timer started! Type the paragraph below and press ENTER when done:\n", "GREEN");
        System.out.print("  > ");
    }

    // ─────────────────────────────────────────────────────────────
    // CAPTURE USER INPUT (with start/end timing)
    // ─────────────────────────────────────────────────────────────
    static String captureInput() {
        // Timer begins the moment the user presses the first key,
        // but since console input is line-buffered we start before
        // nextLine() and stop after — this is the standard approach
        // for console-based typing tests.
        long start = System.currentTimeMillis();
        String input = SCANNER.nextLine();
        long end   = System.currentTimeMillis();

        // Store timing inside a thread-local-style holder via a
        // simple wrapper so analyse() can receive it.
        lastStartMs = start;
        lastEndMs   = end;
        return input;
    }
    // Timing holders (package-private for clarity)
    static long lastStartMs = 0;
    static long lastEndMs   = 0;

    // ─────────────────────────────────────────────────────────────
    // ANALYSIS ENGINE
    // ─────────────────────────────────────────────────────────────
    static Result analyse(String original, String userInput) {
        long elapsedMs = lastEndMs - lastStartMs;
        double seconds = elapsedMs / 1000.0;
        // Guard against impossibly fast input (< 1 second)
        if (seconds < 1.0) seconds = 1.0;

        String[] origWords = tokenise(original);
        String[] userWords = tokenise(userInput);

        int totalOriginal  = origWords.length;
        int totalTyped     = userWords.length;
        int correctWords   = 0;
        int incorrectWords = 0;
        int missingWords   = 0;
        int extraWords     = 0;

        // Build comparison list (up to max of both lengths)
        int maxLen = Math.max(totalOriginal, totalTyped);
        List<WordComparison> comparisons = new ArrayList<>();

        for (int i = 0; i < maxLen; i++) {
            String orig = (i < totalOriginal) ? origWords[i] : null;
            String typed = (i < totalTyped)   ? userWords[i]  : null;

            if (orig == null) {
                // Extra word typed
                comparisons.add(new WordComparison(null, typed, CompStatus.EXTRA));
                extraWords++;
            } else if (typed == null) {
                // Missing word
                comparisons.add(new WordComparison(orig, null, CompStatus.MISSING));
                missingWords++;
            } else if (orig.equalsIgnoreCase(typed)) {
                comparisons.add(new WordComparison(orig, typed, CompStatus.CORRECT));
                correctWords++;
            } else {
                comparisons.add(new WordComparison(orig, typed, CompStatus.WRONG));
                incorrectWords++;
            }
        }

        int totalErrors = incorrectWords + missingWords + extraWords;
        double accuracy = (totalOriginal > 0)
                ? Math.min(100.0, (correctWords * 100.0) / totalOriginal)
                : 0.0;
        double wpm = calculateWPM(totalTyped, seconds);

        return new Result(seconds, wpm, accuracy, totalErrors,
                incorrectWords, missingWords, extraWords,
                correctWords, totalOriginal, totalTyped, comparisons);
    }

    // ─────────────────────────────────────────────────────────────
    // HELPER: WPM
    // ─────────────────────────────────────────────────────────────
    static double calculateWPM(int wordCount, double seconds) {
        double minutes = seconds / 60.0;
        return wordCount / minutes;
    }

    // ─────────────────────────────────────────────────────────────
    // HELPER: TOKENISE (clean + split)
    // ─────────────────────────────────────────────────────────────
    static String[] tokenise(String text) {
        // Remove punctuation, trim, split on whitespace
        String cleaned = cleanText(text);
        if (cleaned.isEmpty()) return new String[0];
        return cleaned.split("\\s+");
    }

    static String cleanText(String text) {
        // Remove all punctuation characters, collapse spaces
        return text.replaceAll("[^a-zA-Z0-9\\s]", "")
                   .replaceAll("\\s+", " ")
                   .trim()
                   .toLowerCase();
    }

    // ─────────────────────────────────────────────────────────────
    // DISPLAY RESULTS
    // ─────────────────────────────────────────────────────────────
    static void displayResults(Result r, String original, String userInput) {
        System.out.println();
        printSectionHeader("RESULTS");

        // ── Core metrics ──────────────────────────────────────────
        System.out.printf("  %-22s %s%n",  "Time Taken:",
                formatTime(r.seconds));
        System.out.printf("  %-22s %.1f WPM%n", "Typing Speed:", r.wpm);
        System.out.printf("  %-22s %.1f%%%n",   "Accuracy:",     r.accuracy);
        System.out.printf("  %-22s %d%n",        "Total Errors:", r.totalErrors);
        System.out.println();
        System.out.printf("  %-22s %d / %d%n",  "Correct Words:",
                r.correctWords, r.totalOriginal);
        System.out.printf("  %-22s %d%n",  "Incorrect Words:", r.incorrectWords);
        System.out.printf("  %-22s %d%n",  "Missing Words:",   r.missingWords);
        System.out.printf("  %-22s %d%n",  "Extra Words:",     r.extraWords);

        // ── Performance badge ─────────────────────────────────────
        System.out.println();
        System.out.println("  " + performanceBadge(r.wpm, r.accuracy));

        // ── Word-by-word error highlight ──────────────────────────
        System.out.println();
        printSectionHeader("WORD-BY-WORD ANALYSIS");
        System.out.println();
        printWordAnalysis(r.comparisons);

        System.out.println();
        printDivider();
    }

    // ─────────────────────────────────────────────────────────────
    // WORD-BY-WORD ANALYSIS TABLE
    // ─────────────────────────────────────────────────────────────
    static void printWordAnalysis(List<WordComparison> comparisons) {
        System.out.printf("  %-4s  %-22s %-22s %s%n",
                "#", "Expected", "You Typed", "Status");
        System.out.println("  " + "─".repeat(60));

        int idx = 1;
        for (WordComparison wc : comparisons) {
            String exp    = wc.original != null ? wc.original : "(—)";
            String typed  = wc.typed    != null ? wc.typed    : "(—)";
            String status;
            switch (wc.status) {
                case CORRECT: status = "✔  Correct";   break;
                case WRONG:   status = "✘  Wrong";     break;
                case MISSING: status = "⚠  Missing";   break;
                case EXTRA:   status = "+  Extra";     break;
                default:      status = "?";
            }
            System.out.printf("  %-4d  %-22s %-22s %s%n",
                    idx++, exp, typed, status);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // PERFORMANCE BADGE
    // ─────────────────────────────────────────────────────────────
    static String performanceBadge(double wpm, double accuracy) {
        if (accuracy >= 98 && wpm >= 60) return "🏆  EXPERT     — Outstanding performance!";
        if (accuracy >= 95 && wpm >= 45) return "🥇  ADVANCED   — Great job!";
        if (accuracy >= 90 && wpm >= 30) return "🥈  PROFICIENT — Good effort, keep going!";
        if (accuracy >= 80 && wpm >= 20) return "🥉  BEGINNER   — Practice makes perfect.";
        return "📝  NOVICE     — Don't give up, try again!";
    }

    // ─────────────────────────────────────────────────────────────
    // SAVE RESULTS TO FILE
    // ─────────────────────────────────────────────────────────────
    static void offerSave(Result r, String original, String userInput, int difficulty) {
        System.out.print("\n  💾  Save results to a file? (Y/N): ");
        String choice = SCANNER.nextLine().trim();
        if (choice.equalsIgnoreCase("Y")) {
            saveToFile(r, original, userInput, difficulty);
        }
    }

    static void saveToFile(Result r, String original, String userInput, int difficulty) {
        String filename = "typing_result_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                + ".txt";
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("========================================");
            pw.println("  TYPING SPEED & ACCURACY ANALYZER");
            pw.println("  " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm:ss")));
            pw.println("========================================");
            pw.println();
            pw.println("DIFFICULTY : " + DIFFICULTY_LABELS[difficulty]);
            pw.println();
            pw.println("ORIGINAL TEXT:");
            pw.println(original);
            pw.println();
            pw.println("YOUR INPUT:");
            pw.println(userInput);
            pw.println();
            pw.println("RESULTS:");
            pw.printf("  Time Taken    : %s%n",   formatTime(r.seconds));
            pw.printf("  Typing Speed  : %.1f WPM%n", r.wpm);
            pw.printf("  Accuracy      : %.1f%%%n",   r.accuracy);
            pw.printf("  Total Errors  : %d%n",        r.totalErrors);
            pw.printf("  Correct Words : %d / %d%n",   r.correctWords, r.totalOriginal);
            pw.printf("  Incorrect     : %d%n",         r.incorrectWords);
            pw.printf("  Missing       : %d%n",         r.missingWords);
            pw.printf("  Extra         : %d%n",         r.extraWords);
            pw.println();
            pw.println(performanceBadge(r.wpm, r.accuracy));
            pw.println("========================================");

            printColored("  ✅  Results saved to: " + filename + "\n", "GREEN");
        } catch (IOException e) {
            printColored("  ⚠  Could not save file: " + e.getMessage() + "\n", "YELLOW");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // RETRY PROMPT
    // ─────────────────────────────────────────────────────────────
    static boolean askRetry() {
        while (true) {
            System.out.print("\n  🔄  Do you want to try again? (Y/N): ");
            String input = SCANNER.nextLine().trim();
            if (input.equalsIgnoreCase("Y")) return true;
            if (input.equalsIgnoreCase("N")) return false;
            printColored("  ⚠  Please enter Y or N.\n", "YELLOW");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // FORMATTING UTILITIES
    // ─────────────────────────────────────────────────────────────
    static String formatTime(double seconds) {
        int mins = (int) seconds / 60;
        int secs = (int) seconds % 60;
        if (mins > 0) return String.format("%d min %02d sec", mins, secs);
        return String.format("%.1f seconds", seconds);
    }

    static void printBanner() {
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════════════════╗");
        System.out.println("  ║       TYPING SPEED & ACCURACY ANALYZER  v1.0         ║");
        System.out.println("  ║      Measure your WPM, Accuracy, and Errors          ║");
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
        System.out.println();
    }

    static void printSectionHeader(String title) {
        System.out.println("  ── " + title + " " + "─".repeat(Math.max(0, 48 - title.length())));
    }

    static void printDivider() {
        System.out.println("  " + "═".repeat(54));
    }

    // Minimal ANSI colour (gracefully degrades on non-ANSI terminals)
    static void printColored(String text, String colour) {
        String code;
        switch (colour) {
            case "GREEN":  code = "\u001B[32m"; break;
            case "YELLOW": code = "\u001B[33m"; break;
            case "CYAN":   code = "\u001B[36m"; break;
            default:       code = "";
        }
        System.out.print(code + text + "\u001B[0m");
    }

    // ─────────────────────────────────────────────────────────────
    // DATA CLASSES
    // ─────────────────────────────────────────────────────────────

    enum CompStatus { CORRECT, WRONG, MISSING, EXTRA }

    static class WordComparison {
        final String original;
        final String typed;
        final CompStatus status;

        WordComparison(String original, String typed, CompStatus status) {
            this.original = original;
            this.typed    = typed;
            this.status   = status;
        }
    }

    static class Result {
        final double seconds;
        final double wpm;
        final double accuracy;
        final int    totalErrors;
        final int    incorrectWords;
        final int    missingWords;
        final int    extraWords;
        final int    correctWords;
        final int    totalOriginal;
        final int    totalTyped;
        final List<WordComparison> comparisons;

        Result(double seconds, double wpm, double accuracy,
               int totalErrors, int incorrectWords, int missingWords,
               int extraWords, int correctWords, int totalOriginal,
               int totalTyped, List<WordComparison> comparisons) {
            this.seconds        = seconds;
            this.wpm            = wpm;
            this.accuracy       = accuracy;
            this.totalErrors    = totalErrors;
            this.incorrectWords = incorrectWords;
            this.missingWords   = missingWords;
            this.extraWords     = extraWords;
            this.correctWords   = correctWords;
            this.totalOriginal  = totalOriginal;
            this.totalTyped     = totalTyped;
            this.comparisons    = comparisons;
        }
    }
}