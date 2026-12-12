import java.util.*;

public final class CPCompass {
    public record Topic(String id, String name, List<String> prerequisites) {
        public Topic { prerequisites = List.copyOf(prerequisites); }
    }
    public record Gap(String topicId, List<String> weakPrerequisiteIds,
                      List<String> unassessedPrerequisiteIds, String explanation) {}

    public static final List<Topic> TOPICS = List.of(
        new Topic("arrays", "Arrays", List.of()),
        new Topic("sorting", "Sorting", List.of("arrays")),
        new Topic("binary-search", "Binary Search", List.of("sorting")),
        new Topic("recursion", "Recursion", List.of()),
        new Topic("trees", "Trees", List.of("recursion")),
        new Topic("tree-dfs", "Tree DFS", List.of("trees"))
    );
    private static final int THRESHOLD = 70;
    private enum State { LOW, MASTERED, UNKNOWN }
    private static State state(Integer score) {
        if (score == null || score < 0 || score > 100) return State.UNKNOWN;
        return score < THRESHOLD ? State.LOW : State.MASTERED;
    }

    // Postorder DFS puts foundational topics first, even through mastered topics.
    private static void visit(Topic topic, Map<String, Topic> index, Set<String> seen,
                              List<String> order) {
        for (String id : topic.prerequisites()) {
            if (!index.containsKey(id) || !seen.add(id)) continue;
            visit(index.get(id), index, seen, order);
            order.add(id);
        }
    }

    private static String names(List<String> ids, Map<String, Topic> index) {
        var labels = ids.stream().map(id -> index.get(id).name()).toList();
        int last = labels.size() - 1;
        return last == 0 ? labels.get(0) :
            String.join(", ", labels.subList(0, last)) + " and " + labels.get(last);
    }

    public static List<Gap> detectGaps(Map<String, Integer> mastery, List<Topic> topics) {
        if (mastery == null || topics == null) return List.of();
        Map<String, Topic> index = new LinkedHashMap<>();
        for (Topic t : topics) index.putIfAbsent(t.id(), t);
        List<Gap> result = new ArrayList<>();
        for (Topic t : index.values()) {
            Integer score = mastery.get(t.id());
            if (state(score) != State.LOW) continue;
            Set<String> seen = new HashSet<>();
            seen.add(t.id());
            List<String> order = new ArrayList<>();
            visit(t, index, seen, order);
            var weak = order.stream().filter(id -> state(mastery.get(id)) == State.LOW).toList();
            var pending = order.stream().filter(id -> state(mastery.get(id)) == State.UNKNOWN).toList();
            if (weak.isEmpty() && pending.isEmpty()) continue;
            String message = t.name() + " is at " + score + "%.";
            if (!weak.isEmpty()) {
                message += " " + names(weak, index) + (weak.size() == 1
                    ? " also has a low practice score, so reviewing it may help."
                    : " also have low practice scores, so reviewing them may help.");
            }
            if (!pending.isEmpty()) message += " Needs assessment: " + names(pending, index) + ".";
            result.add(new Gap(t.id(), weak, pending, message));
        }
        return List.copyOf(result);
    }

    private static String colour(String text, State s, boolean enabled) {
        if (!enabled) return text;
        int code = switch (s) { case LOW -> 31; case MASTERED -> 32; case UNKNOWN -> 90; };
        return "\033[" + code + "m" + text + "\033[0m";
    }

    // Render the two fixed paths defined by TOPICS in groups of three.
    public static String skillGraph(Map<String, Integer> mastery, boolean ansi, boolean narrow) {
        StringBuilder graph = new StringBuilder();
        graph.append(colour("Mastered >= " + THRESHOLD + "%", State.MASTERED, ansi))
             .append(narrow ? "\n" : " | ")
             .append(colour("Low < " + THRESHOLD + "%", State.LOW, ansi))
             .append(narrow ? "\n" : " | ")
             .append(colour("Not assessed", State.UNKNOWN, ansi));
        for (Topic t : TOPICS) {
            graph.append(t.prerequisites().isEmpty() ? "\n\n" : narrow ? "\n    ↓\n" : " → ");
            Integer score = mastery == null ? null : mastery.get(t.id());
            State s = state(score);
            String label = s == State.UNKNOWN ? "Not assessed" : score + "%";
            graph.append(colour("[" + t.name() + " " + label + "]", s, ansi));
        }
        return graph.toString();
    }

    private static final Map<String, String> EXERCISES = Map.of(
        "arrays", "Find the largest element in an array",
        "sorting", "Sort five integers using bubble sort",
        "binary-search", "Find a number in a sorted array using Binary Search",
        "recursion", "Calculate a factorial using recursion",
        "trees", "Create a tree with two children using a C struct",
        "tree-dfs", "Print a tree in preorder using recursion"
    );

    public static String gapAnalysis(Map<String, Integer> mastery) {
        if (mastery == null || TOPICS.stream().noneMatch(t -> state(mastery.get(t.id())) != State.UNKNOWN))
            return "Complete a C exercise to get your first score. Try " + EXERCISES.get("arrays") + ".";
        var gaps = detectGaps(mastery, TOPICS);
        String summary = gaps.isEmpty() ? "No prerequisite gaps found for the topics assessed so far."
            : String.join("\n", gaps.stream().map(Gap::explanation).toList());
        // Start with the earliest unfinished foundation of the first weak topic.
        for (Topic t : TOPICS) {
            if (state(mastery.get(t.id())) != State.LOW) continue;
            var candidates = new HashSet<String>();
            candidates.add(t.id());
            for (Gap g : gaps) {
                if (g.topicId().equals(t.id())) {
                    candidates.addAll(g.weakPrerequisiteIds());
                    candidates.addAll(g.unassessedPrerequisiteIds());
                }
            }
            for (Topic next : TOPICS) {
                if (candidates.contains(next.id()))
                    return summary + "\nNext C exercise (" + next.name() + ") — " + EXERCISES.get(next.id()) + ".";
            }
        }
        return summary;
    }
}
