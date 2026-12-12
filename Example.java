import java.util.*;
class Example {
    private static void display(String text) {
        if (!java.nio.charset.Charset.defaultCharset().newEncoder().canEncode(text)) {
            text = text.replace("→", "->").replace("↓", "v").replace("—", "-");
        }
        System.out.println(text);
    }

    public static void main(String[] args) {
        // Sample scores from C exercises. Omit a topic if it has no score.
        var scores = Map.of("arrays", 20, "sorting", 30, "binary-search", 0,
                            "recursion", 40, "trees", 10, "tree-dfs", 0);
        display(CPCompass.skillGraph(scores, System.console() != null, args.length > 0));
        display(CPCompass.gapAnalysis(scores));
    }
}

