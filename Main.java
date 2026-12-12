import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class Main {
    private List<PracticeHistory.Attempt> attempts = List.of();
    private Map<String, SkillMastery.Mastery> baselineMastery = Map.of();
    private String selectedQuizTopic;
    private final Path savePath;

    public Main(Path savePath) { this.savePath = savePath; }
    public List<PracticeHistory.Attempt> attempts() { return attempts; }
    public Map<String, SkillMastery.Mastery> baselineMastery() { return baselineMastery; }
    public String selectedQuizTopic() { return selectedQuizTopic; }
    public Map<String, SkillMastery.Mastery> mastery() {
        return SkillMastery.calculateMastery(attempts, topics());
    }
    private List<PracticeHistory.Topic> topics() {
        return attempts.stream().anyMatch(a -> PracticeHistory.TOPICS.stream().noneMatch(t -> t.id().equals(a.topicId())))
            ? PracticeHistory.ALL : PracticeHistory.TOPICS;
    }
    public void restore() throws IOException {
        PracticeHistory.SavedData saved = PracticeHistory.load(savePath);
        attempts = saved.attempts(); baselineMastery = saved.baseline(); selectedQuizTopic = null;
    }
    public void loadDemo() throws IOException {
        List<PracticeHistory.Attempt> demo = PracticeHistory.demoAttempts();
        Map<String, SkillMastery.Mastery> baseline = SkillMastery.calculateMastery(demo, PracticeHistory.TOPICS);
        PracticeHistory.save(new PracticeHistory.SavedData(demo, baseline), savePath);
        attempts = demo; baselineMastery = baseline; selectedQuizTopic = null;
    }
    /** Called by the teammate's quiz; results describe C exercises, not Java exercises. */
    public void completeQuiz(List<PracticeHistory.Attempt> results) throws IOException {
        PracticeHistory.SavedData saved = PracticeHistory.load(savePath);
        List<PracticeHistory.Attempt> next = PracticeHistory.appendAttempts(saved.attempts(), results);
        PracticeHistory.save(new PracticeHistory.SavedData(next, saved.baseline()), savePath);
        attempts = next;
        baselineMastery = saved.baseline();
    }
    public void reset() throws IOException {
        if (Files.isDirectory(savePath)) throw new IOException("Expected a save file; found a directory.");
        Files.deleteIfExists(savePath);
        attempts = List.of(); baselineMastery = Map.of(); selectedQuizTopic = null;
    }
    private static int choice(Scanner input, PrintStream out, int min, int max) {
        while (true) {
            out.print("> ");
            if (!input.hasNextLine()) return -1;
            String line = input.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) { /* Ask again below. */ }
            out.printf("Enter a number from %d to %d.%n", min, max);
        }
    }
    private int topicChoice(Scanner input, PrintStream out, boolean allowAll) {
        if (allowAll) out.println("0 All topics");
        for (int i = 0; i < topics().size(); i++)
            out.printf("%d %s%n", i + 1, topics().get(i).name());
        return choice(input, out, allowAll ? 0 : 1, topics().size());
    }
    public void run(Scanner input, PrintStream out) {
        try { restore(); }
        catch (IOException e) { out.println("Saved data is invalid or unreadable; file unchanged. " + e.getMessage()); }
        out.println("CP Compass - practice C programming (application built in Java)");
        while (true) {
            out.println("\n1 Dashboard\n2 Practice history\n3 Load demo student\n4 Reset demo"
                    + "\n5 Prerequisite graph\n6 Gap analysis\n7 Learning path\n8 Quiz topic selection"
                    + "\n9 Progress comparison\n0 Exit");
            int option = choice(input, out, 0, 9);
            if (option <= 0) return;
            try {
                switch (option) {
                    case 1 -> SkillMastery.display(mastery(), topics(), out);
                    case 2 -> {
                        int topic = topicChoice(input, out, true);
                        if (topic < 0) return;
                        PracticeHistory.display(attempts, topic == 0 ? null : topics().get(topic - 1).id(), out);
                    }
                    case 3 -> { loadDemo(); out.println("Loaded and saved 24 demo attempts and baseline."); }
                    case 4 -> { reset(); out.println("Attempts and baseline cleared; saved data removed."); }
                    case 8 -> {
                        int topic = topicChoice(input, out, false);
                        if (topic < 0) return;
                        selectedQuizTopic = topics().get(topic - 1).id();
                        out.println("Selected " + selectedQuizTopic + ". C quiz awaits teammate integration.");
                    }
                    default -> out.println("Placeholder: this feature awaits teammate integration.");
                }
            } catch (IOException | IllegalArgumentException e) {
                out.println("Action failed; student state unchanged. " + e.getMessage());
            }
        }
    }
    public static void main(String[] args) {
        new Main(Path.of("cp_compass.save")).run(new Scanner(System.in), System.out);
    }
}


