import java.io.PrintStream;
import java.util.*;

public final class SkillMastery {
    public record Mastery(int attemptCount, int correctCount) {
        public Mastery {
            if (attemptCount < 0 || attemptCount > PracticeHistory.MAX_ATTEMPTS
                    || correctCount < 0 || correctCount > attemptCount)
                throw new IllegalArgumentException("Invalid mastery counts.");
        }
        public OptionalDouble score() {
            return attemptCount == 0 ? OptionalDouble.empty() : OptionalDouble.of(100.0 * correctCount / attemptCount);
        }
        // Provisional thresholds: confirm with the integration team.
        public String status() {
            return attemptCount == 0 ? "Unassessed" : score().getAsDouble() >= 75 ? "Strong"
                    : score().getAsDouble() >= 50 ? "Developing" : "Needs practice";
        }
    }

    public static Map<String, Mastery> calculateMastery(List<PracticeHistory.Attempt> attempts,
                                                       List<PracticeHistory.Topic> topics) {
        if (attempts.size() > PracticeHistory.MAX_ATTEMPTS)
            throw new IllegalArgumentException("Maximum 1000 attempts.");
        Map<String, Mastery> result = new LinkedHashMap<>();
        for (PracticeHistory.Topic t : topics)
            if (result.put(t.id(), new Mastery(0, 0)) != null)
                throw new IllegalArgumentException("Duplicate topic ID.");
        for (PracticeHistory.Attempt a : attempts) {
            Mastery m = result.get(a.topicId());
            if (m == null) throw new IllegalArgumentException("Attempt topic is missing from topics.");
            result.put(a.topicId(), new Mastery(m.attemptCount() + 1, m.correctCount() + (a.correct() ? 1 : 0)));
        }
        return Collections.unmodifiableMap(result);
    }

    public static void display(Map<String, Mastery> mastery, List<PracticeHistory.Topic> topics, PrintStream out) {
        int total = 0, correct = 0;
        out.println("Topic          Attempts  Score    Status          Progress");
        for (PracticeHistory.Topic t : topics) {
            Mastery m = Objects.requireNonNull(mastery.get(t.id()), "Missing topic mastery");
            total += m.attemptCount(); correct += m.correctCount();
            if (m.score().isEmpty()) out.printf("%-14s %8d  N/A      Unassessed      Not assessed%n", t.id(), 0);
            else {
                double score = m.score().getAsDouble();
                int filled = (int)(score / 5);
                out.printf(Locale.ROOT, "%-14s %8d  %6.1f%%  %-15s [%s%s]%n", t.id(), m.attemptCount(),
                        score, m.status(), "#".repeat(filled), "-".repeat(20 - filled));
            }
        }
        out.printf("Total attempts: %d | Overall accuracy: ", total);
        if (total == 0) out.println("N/A (no attempts yet)");
        else out.printf(Locale.ROOT, "%.1f%% (%d/%d correct)%n", 100.0 * correct / total, correct, total);
    }
}

