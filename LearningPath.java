import java.util.*;

public final class LearningPath {
    public record Topic(String id, List<String> prerequisites) {
        public Topic { prerequisites = List.copyOf(prerequisites); }
    }
    public record PathStep(String topicId, boolean diagnostic, String reason) {}
    public static final List<Topic> TOPICS = List.of(
        new Topic("variables", List.of()), new Topic("conditions", List.of("variables")),
        new Topic("loops", List.of("conditions")), new Topic("arrays", List.of("variables")),
        new Topic("strings", List.of("arrays")), new Topic("functions", List.of("variables")));

    public static List<PathStep> generatePath(Map<String,Integer> mastery, List<Topic> topics) {
        Map<String,Topic> index = new LinkedHashMap<>();
        for (Topic topic : topics) {
            if (index.put(topic.id(), topic) != null)
                throw new IllegalArgumentException("Duplicate topic: " + topic.id());
            Integer score = mastery.get(topic.id());
            if (score != null && (score < 0 || score > 100))
                throw new IllegalArgumentException("Invalid score for " + topic.id());
        }
        List<Topic> targets = new ArrayList<>(topics);
        targets.sort(Comparator.comparingInt(topic -> Optional.ofNullable(mastery.get(topic.id())).orElse(101)));
        Map<String,PathStep> steps = new LinkedHashMap<>();
        Set<String> done = new HashSet<>();
        for (Topic topic : targets)
            visit(topic.id(), index, mastery, steps, done, new LinkedHashSet<>());
        return steps.values().stream().limit(3).toList();
    }

    private static void visit(String id, Map<String,Topic> index,
                              Map<String,Integer> mastery, Map<String,PathStep> steps,
                              Set<String> done, LinkedHashSet<String> visiting) {
        if (done.contains(id)) return;
        Topic topic = index.get(id);
        if (topic == null) throw new IllegalArgumentException("Unknown prerequisite: " + id);
        if (!visiting.add(id)) throw new IllegalArgumentException("Prerequisite cycle at " + id);
        for (String prerequisite : topic.prerequisites())
            visit(prerequisite, index, mastery, steps, done, visiting);
        visiting.remove(id);
        done.add(id);
        Integer score = mastery.get(id);
        if (score != null && score >= 70) return;
        String reason = score == null ? "Not assessed. Take a diagnostic quiz."
            : "Your practice score is " + score + "%, below 70%.";
        if (!visiting.isEmpty()) {
            var chain = new ArrayList<>(visiting);
            Collections.reverse(chain);
            String previous = id;
            var links = new StringJoiner(", and ");
            for (String dependent : chain) {
                Integer dependentScore = mastery.get(dependent);
                String label = dependentScore == null ? dependent : dependent + " (" + dependentScore + "%)";
                links.add(label + " builds on " + previous);
                previous = dependent;
            }
            reason += " Start here because " + links + ".";
        }
        else if (!topic.prerequisites().isEmpty()) reason += " Builds on " + String.join(", ", topic.prerequisites()) + ".";
        steps.put(id, new PathStep(id, score == null, reason));
    }
}
