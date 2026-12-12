import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public final class CodeReview {
    public record Suggestion(int firstLine, int lastLine, String action, String reason) {}
    private record Token(String text, int line) {}

    private static final Pattern LEXEME = Pattern.compile(
        "(?m)\\n|//[^\\n]*|/\\*(?s:.*?)(?:\\*/|\\z)|" +
        "\"(?:\\\\[\\s\\S]|[^\"\\\\\\n])*+(?:\"|$)|'(?:\\\\[\\s\\S]|[^'\\\\\\n])*+(?:'|$)|" +
        "[A-Za-z_0-9]+|%:|[^\\s]");

    public static List<Suggestion> review(String source) {
        String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
        var tokens = new ArrayList<Token>();
        var logical = new StringBuilder(normalized.length());
        int[] physicalLines = new int[normalized.length()];
        int line = 1;
        for (int index = 0; index < normalized.length(); index++) {
            if (normalized.startsWith("\\\n", index)) {
                index++;
                line++;
                continue;
            }
            char character = normalized.charAt(index);
            physicalLines[logical.length()] = line;
            logical.append(character);
            if (character == '\n') line++;
        }
        var matcher = LEXEME.matcher(logical);
        boolean lineStart = true, directive = false;
        while (matcher.find()) {
            String word = matcher.group();
            if (word.equals("\n")) {
                lineStart = true;
                directive = false;
                continue;
            }
            if (word.startsWith("//") || word.startsWith("/*")) continue;
            if (lineStart && (word.equals("#") || word.equals("%:"))) {
                directive = true;
                tokens.add(new Token("#", physicalLines[matcher.start()]));
            }
            lineStart = false;
            if (!directive)
                tokens.add(new Token(word, physicalLines[matcher.start()]));
        }
        List<Suggestion> results = new ArrayList<>();
        for (int pos = 0; pos < tokens.size(); pos++) {
            if ((pos == 0 || matches(tokens, pos - 1, "{") || matches(tokens, pos - 1, ";")
                    || matches(tokens, pos - 1, "}")) && matches(tokens, pos, "puts", "(")
                    && pos + 4 < tokens.size() && tokens.get(pos + 2).text.startsWith("\"")
                    && matches(tokens, pos + 3, ")", ";")) {
                String literal = tokens.get(pos + 2).text;
                int end = pos + 5;
                while (matches(tokens, end, "puts", "(", literal, ")", ";")) end += 5;
                int count = (end - pos) / 5;
                if (count >= 3) {
                    results.add(new Suggestion(tokens.get(pos).line, tokens.get(end - 1).line,
                        "Use a counted loop with " + count + " iterations around one puts call.",
                        "The same output statement appears " + count + " times. A loop keeps one copy to maintain."));
                    pos = end - 1;
                }
            } else if (matches(tokens, pos, "if", "(")) {
                int depth = 1, end = pos + 2;
                while (end < tokens.size() && depth > 0) {
                    String token = tokens.get(end++).text;
                    if (token.equals("(")) depth++;
                    if (token.equals(")")) depth--;
                }
                int tail = booleanTail(tokens, end);
                if (depth == 0 && tail > end)
                    results.add(new Suggestion(tokens.get(pos).line, tokens.get(tail - 1).line,
                        "Replace the two branches with return !!(condition); using the original condition.",
                        "In C, double negation evaluates the condition once and produces exactly 0 or 1."));
            }
        }
        return List.copyOf(results);
    }

    private static int booleanTail(List<Token> tokens, int start) {
        int end = start;
        for (String value : List.of("1", "0")) {
            if (value.equals("0") && !matches(tokens, end++, "else")) return start;
            boolean braces = matches(tokens, end, "{");
            if (braces) end++;
            if (!matches(tokens, end, "return", value, ";")) return start;
            end += 3;
            if (braces && !matches(tokens, end++, "}")) return start;
        }
        return end;
    }
    private static boolean matches(List<Token> tokens, int start, String... words) {
        if (start + words.length > tokens.size()) return false;
        for (int index = 0; index < words.length; index++)
            if (!words[index].equals(tokens.get(start + index).text)) return false;
        return true;
    }

    public static void main(String[] args) throws java.io.IOException {
        if (args.length != 1) throw new IllegalArgumentException("Usage: java CodeReview student.c");
        var suggestions = review(Files.readString(Path.of(args[0])));
        if (suggestions.isEmpty()) System.out.println("No matching simplifications found.");
        for (var item : suggestions)
            System.out.printf("Lines %d-%d: %s %s%n", item.firstLine, item.lastLine, item.action, item.reason);
    }
}
