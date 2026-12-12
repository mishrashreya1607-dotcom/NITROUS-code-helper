import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Practice records for students learning C; the application itself uses Java. */
public final class PracticeHistory {
    public static final int MAX_ATTEMPTS = 1000;
    public record Topic(String id, String name, List<String> prerequisites) {
        public Topic {
            if (id == null || id.isBlank() || name == null || name.isBlank())
                throw new IllegalArgumentException("Topic ID and name must not be blank.");
            prerequisites = List.copyOf(prerequisites);
        }
    }
    public record Attempt(String topicId, String problemTitle, boolean correct) {
        public Attempt {
            if (ALL.stream().noneMatch(t -> t.id().equals(topicId)))
                throw new IllegalArgumentException("Unknown topic: " + topicId);
            if (problemTitle == null || problemTitle.isBlank() || problemTitle.length() > 120
                    || problemTitle.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Use a problem title of 1-120 characters without control characters.");
        }
    }
    // Prerequisites are provisional until confirmed by the team.
    public static final List<Topic> TOPICS = List.of(
        new Topic("arrays", "Arrays in C", List.of()),
        new Topic("sorting", "Sorting in C", List.of("arrays")),
        new Topic("binary-search", "Binary search in C", List.of("sorting")),
        new Topic("recursion", "Recursion in C", List.of()),
        new Topic("trees", "Trees using C structs", List.of("recursion")),
        new Topic("tree-dfs", "Tree DFS in C", List.of("recursion", "trees")));

    public static final List<Topic> ALL = combined();
    private static List<Topic> combined() {
        var list = new ArrayList<Topic>();
        for (var t : LearningPath.TOPICS)
            list.add(new Topic(t.id(), t.id(), t.prerequisites()));
        for (var t : TOPICS) if (!t.id().equals("arrays")) list.add(t);
        return List.copyOf(list);
    }

    public record SavedData(List<Attempt> attempts, Map<String, SkillMastery.Mastery> baseline) {
        public SavedData {
            attempts = List.copyOf(attempts);
            baseline = Map.copyOf(baseline);
            if (attempts.size() > MAX_ATTEMPTS) throw new IllegalArgumentException("Attempt limit exceeded.");
            if (!baseline.isEmpty()) {
                long count = baseline.values().stream().mapToLong(SkillMastery.Mastery::attemptCount).sum();
                if (count > attempts.size() || !baseline.equals(
                        SkillMastery.calculateMastery(attempts.subList(0, (int)count), TOPICS)))
                    throw new IllegalArgumentException("Baseline does not match the starting attempts.");
            }
        }
    }

    public static List<Attempt> demoAttempts() {
        String[][] titles = {
            {"C: find maximum in an array", "C: reverse an array", "C: rotate an array", "C: prefix sums"},
            {"C: bubble sort", "C: selection sort", "C: insertion sort", "C: merge sorted arrays"},
            {"C: binary search target", "C: first occurrence", "C: lower bound", "C: search rotated array"},
            {"C: recursive factorial", "C: recursive digit sum", "C: recursive power", "C: Tower of Hanoi"},
            {"C: count struct tree nodes", "C: tree height", "C: count leaves", "C: balanced tree"},
            {"C: preorder traversal", "C: inorder traversal", "C: postorder traversal", "C: root-to-leaf sum"}};
        int[] correct = {1, 1, 0, 3, 2, 1};
        List<Attempt> result = new ArrayList<>();
        for (int t = 0; t < TOPICS.size(); t++)
            for (int i = 0; i < 4; i++) result.add(new Attempt(TOPICS.get(t).id(), titles[t][i], i < correct[t]));
        return List.copyOf(result);
    }

    public static List<Attempt> appendAttempts(List<Attempt> existing, List<Attempt> batch) {
        Objects.requireNonNull(existing); Objects.requireNonNull(batch);
        if ((long)existing.size() + batch.size() > MAX_ATTEMPTS)
            throw new IllegalArgumentException("Maximum 1000 attempts. No results were added.");
        List<Attempt> combined = new ArrayList<>(existing);
        combined.addAll(batch);
        return List.copyOf(combined); // Rejects null records without modifying either input.
    }

    public static List<Attempt> filter(List<Attempt> attempts, String topicId) {
        if (topicId == null) return List.copyOf(attempts);
        if (ALL.stream().noneMatch(t -> t.id().equals(topicId)))
            throw new IllegalArgumentException("Unknown topic filter.");
        return attempts.stream().filter(a -> a.topicId().equals(topicId)).toList();
    }

    public static void display(List<Attempt> attempts, String topicId, PrintStream out) {
        out.printf("%-14s | %-38s | Result%n", "Topic", "C problem title");
        List<Attempt> rows = filter(attempts, topicId);
        for (Attempt a : rows) out.printf("%-14s | %-38s | %s%n", a.topicId(), a.problemTitle(),
                a.correct() ? "Correct" : "Incorrect");
        if (rows.isEmpty()) out.println("No attempts yet for this selection.");
    }

    public static void save(SavedData data, Path path) throws IOException {
        Path target = path.toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), "compass-", ".tmp");
        try {
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(temp))) {
                out.writeUTF("CP_COMPASS_JAVA_1");
                out.writeInt(data.attempts().size());
                for (Attempt a : data.attempts()) {
                    out.writeUTF(a.topicId()); out.writeUTF(a.problemTitle()); out.writeByte(a.correct() ? 1 : 0);
                }
                out.writeByte(data.baseline().isEmpty() ? 0 : 1);
                if (!data.baseline().isEmpty()) for (Topic t : TOPICS) {
                    SkillMastery.Mastery m = data.baseline().get(t.id());
                    out.writeInt(m.attemptCount()); out.writeInt(m.correctCount());
                }
            }
            try { Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }

    public static SavedData load(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            if (!in.readUTF().equals("CP_COMPASS_JAVA_1")) throw new IOException("Unsupported save format.");
            int count = in.readInt();
            if (count < 0 || count > MAX_ATTEMPTS) throw new IOException("Invalid attempt count.");
            List<Attempt> attempts = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String topic = in.readUTF(), title = in.readUTF();
                int correct = in.readUnsignedByte();
                if (correct > 1) throw new IOException("Invalid attempt result.");
                attempts.add(new Attempt(topic, title, correct == 1));
            }
            int flag = in.readUnsignedByte();
            if (flag > 1) throw new IOException("Invalid baseline flag.");
            Map<String, SkillMastery.Mastery> baseline = new LinkedHashMap<>();
            if (flag == 1) for (Topic t : TOPICS)
                baseline.put(t.id(), new SkillMastery.Mastery(in.readInt(), in.readInt()));
            if (in.read() != -1) throw new IOException("Unexpected trailing data.");
            return new SavedData(attempts, baseline);
        } catch (NoSuchFileException e) { return new SavedData(List.of(), Map.of()); }
        catch (IllegalArgumentException e) { throw new IOException("Invalid saved student data.", e); }
    }
}

