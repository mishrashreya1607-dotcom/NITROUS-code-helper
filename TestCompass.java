import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Runs real console journeys plus the quiz integration API; no external libraries. */
public final class TestCompass {
    private static int checks;
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    @FunctionalInterface private interface Action { void run() throws IOException; }
    private static void rejects(Action action, String message) throws IOException {
        try { action.run(); } catch (IllegalArgumentException | NullPointerException | IOException expected) {
            checks++; return;
        }
        throw new AssertionError(message);
    }
    private static String console(Main app, String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input);
             PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            app.run(scanner, out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
    private static void integrationRegressionTests(Path save) throws IOException {
        Main first = new Main(save);
        first.loadDemo();
        var result = new PracticeHistory.Attempt("arrays", "C: count odd values", true);
        Main quiz = new Main(save);
        quiz.completeQuiz(List.of(result));
        var persisted = PracticeHistory.load(save);
        check(persisted.attempts().equals(PracticeHistory.appendAttempts(first.attempts(), List.of(result))),
                "First quiz after restart preserves all original attempts and appends the answer");
        check(persisted.baseline().equals(first.baselineMastery()) && quiz.baselineMastery().equals(first.baselineMastery()),
                "First quiz after restart retains the starting baseline on disk and in memory");
        Files.delete(save);
        Files.createDirectory(save);
        try {
            rejects(quiz::reset, "Reset must reject even an empty directory");
            check(Files.isDirectory(save) && quiz.attempts().equals(persisted.attempts()), "Rejected reset preserves directory and history");
        } finally { Files.deleteIfExists(save); }
        List<String> prerequisites = new ArrayList<>(List.of("arrays"));
        PracticeHistory.Topic topic = new PracticeHistory.Topic("sorting", "Sorting in C", prerequisites);
        prerequisites.clear();
        check(topic.prerequisites().equals(List.of("arrays")), "Topic must defensively copy prerequisites");
        Main app = new Main(save);
        console(app, "3\n8\n2\n0\n");
        check(app.selectedQuizTopic().equals("sorting"), "Selection exists before restore");
        app.restore();
        check(app.selectedQuizTopic() == null, "Restoring must clear non-persisted quiz selection");
        List<PracticeHistory.Attempt> tooMany = new ArrayList<>(Collections.nCopies(1000,
                new PracticeHistory.Attempt("arrays", "C: array exercise", true)));
        tooMany.add(new PracticeHistory.Attempt("sorting", "C: sorting exercise", true));
        rejects(() -> SkillMastery.calculateMastery(tooMany, PracticeHistory.TOPICS),
                "Mastery must enforce the same total capacity as history");
        app.reset();
    }
    private static void sideEffectTests(Path save) throws IOException {
        Main app = new Main(save); app.loadDemo();
        byte[] saved = Files.readAllBytes(save);
        var baseline = app.baselineMastery();
        app.completeQuiz(List.of());
        check(Arrays.equals(saved, Files.readAllBytes(save)), "Empty quiz batch preserves saved data");
        check(app.baselineMastery().equals(baseline), "Empty quiz preserves baseline");
        List<PracticeHistory.Attempt> batch = new ArrayList<>();
        batch.add(new PracticeHistory.Attempt("arrays", "C: Unicode title \u03c0", true));
        app.completeQuiz(batch); batch.clear();
        check(app.attempts().size() == 25, "Caller cannot mutate appended attempts");
        Main restored = new Main(save); restored.restore();
        check(restored.attempts().equals(app.attempts()), "Unicode persistence");
        check(restored.baselineMastery().equals(baseline), "Saved baseline survives append and restore");
        for (Runnable mutation : List.<Runnable>of(
                () -> app.attempts().clear(), () -> app.baselineMastery().clear(),
                () -> app.mastery().clear(), () -> PracticeHistory.TOPICS.clear(),
                () -> PracticeHistory.TOPICS.get(1).prerequisites().clear())) {
            boolean rejected = false;
            try { mutation.run(); } catch (UnsupportedOperationException expected) { rejected = true; }
            check(rejected, "Public shared state is immutable");
        }
        rejects(() -> SkillMastery.calculateMastery(app.attempts(), List.of()), "Missing topic definitions rejected");
        rejects(() -> SkillMastery.calculateMastery(List.of(),
                List.of(PracticeHistory.TOPICS.get(0), PracticeHistory.TOPICS.get(0))), "Duplicate topics rejected");
        rejects(() -> new PracticeHistory.Topic("", "Arrays", List.of()), "Blank topic ID rejected");
        List<PracticeHistory.Attempt> remainder = Collections.nCopies(975,
                new PracticeHistory.Attempt("recursion", "C: recursive sum", true));
        app.completeQuiz(remainder);
        check(app.attempts().size() == 1000, "Integration permits exactly 1000 attempts");
        saved = Files.readAllBytes(save);
        rejects(() -> app.completeQuiz(List.of(remainder.get(0))), "Integration rejects attempt 1001");
        check(app.attempts().size() == 1000 && app.baselineMastery().equals(baseline), "Overflow preserves state");
        check(Arrays.equals(saved, Files.readAllBytes(save)), "Overflow preserves saved bytes");
        app.reset();
        app.completeQuiz(List.of(new PracticeHistory.Attempt("arrays", "C: sum", true),
                new PracticeHistory.Attempt("sorting", "C: sort", false),
                new PracticeHistory.Attempt("sorting", "C: merge", false)));
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            String text = console(app, "1\n0\n");
            check(text.contains("33.3% (1/3 correct)"), "Unequal topic sizes use weighted accuracy across locales");
            check(text.contains("[####################]"), "100 percent progress bar");
            check(text.contains("[--------------------]"), "Zero percent progress bar");
        } finally { Locale.setDefault(previous); }
        app.loadDemo();
        check(app.attempts().size() == 24 && app.baselineMastery().equals(baseline), "Reload demo retains original definition");
        app.reset();
        System.out.println("PASS: fix side effects, immutable APIs, capacity rollback, Unicode, weighted accuracy and locale");
    }
    @FunctionalInterface private interface Writer { void write(DataOutputStream out) throws IOException; }
    private static void corruptSave(Path save, Writer writer) throws IOException {
        try (DataOutputStream data = new DataOutputStream(Files.newOutputStream(save))) { writer.write(data); }
        rejects(() -> PracticeHistory.load(save), "Malformed save must be rejected");
    }
    private static void persistenceEdgeTests(Path save) throws IOException {
        corruptSave(save, d -> { d.writeUTF("WRONG_VERSION"); });
        for (int count : new int[]{-1, 1001, Integer.MAX_VALUE})
            corruptSave(save, d -> { d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(count); });
        for (int flag : new int[]{2, 255}) {
            corruptSave(save, d -> { d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(0); d.writeByte(flag); });
            corruptSave(save, d -> {
                d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(1);
                d.writeUTF("arrays"); d.writeUTF("C: array sum"); d.writeByte(flag); d.writeByte(0);
            });
        }
        for (String topic : new String[]{"", "unknown"})
            corruptSave(save, d -> {
                d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(1);
                d.writeUTF(topic); d.writeUTF("C: array sum"); d.writeByte(1); d.writeByte(0);
            });
        for (String title : new String[]{"", "bad\ntitle", "x".repeat(121)})
            corruptSave(save, d -> {
                d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(1);
                d.writeUTF("arrays"); d.writeUTF(title); d.writeByte(1); d.writeByte(0);
            });
        for (int[] counts : new int[][]{{-1, 0}, {0, 1}, {1001, 0}, {1, -1}, {1, 1}})
            corruptSave(save, d -> {
                d.writeUTF("CP_COMPASS_JAVA_1"); d.writeInt(0); d.writeByte(1);
                d.writeInt(counts[0]); d.writeInt(counts[1]);
                for (int i = 1; i < 6; i++) { d.writeInt(0); d.writeInt(0); }
            });
        Main app = new Main(save); app.loadDemo();
        byte[] good = Files.readAllBytes(save);
        var before = app.attempts(); var baseline = app.baselineMastery();
        for (int length : new int[]{0, 1, 10, 22, good.length / 2, good.length - 1}) {
            Files.write(save, Arrays.copyOf(good, length));
            rejects(app::restore, "Truncated restore rejected");
            check(app.attempts().equals(before) && app.baselineMastery().equals(baseline), "Failed restore preserves state");
        }
        Files.delete(save);
        Files.createDirectory(save);
        Path blocker = save.resolve("keep.txt"); Files.writeString(blocker, "preserve me");
        try {
            rejects(app::reset, "Reset cannot delete a nonempty directory");
            rejects(() -> app.completeQuiz(List.of(new PracticeHistory.Attempt("arrays", "C: sum", true))),
                    "Failed quiz save must be reported");
            check(app.attempts().equals(before) && app.baselineMastery().equals(baseline), "Save/reset failure retains state");
            check(Files.readString(blocker).equals("preserve me"), "Failed save preserves existing target");
            try (var files = Files.list(save.getParent())) {
                check(files.noneMatch(p -> p.getFileName().toString().startsWith("compass-")), "Temporary save file cleaned up");
            }
        } finally { Files.delete(blocker); Files.delete(save); }
        System.out.println("PASS: malformed fields, truncated restore and failed save/reset preserve student work");
    }
    private static void variedStudentTests(Path save) throws IOException {
        Random random = new Random(20261212L);
        for (int run = 0; run < 50; run++) {
            List<PracticeHistory.Attempt> attempts = new ArrayList<>();
            int[] totals = new int[6], correct = new int[6];
            int count = random.nextInt(1001);
            for (int i = 0; i < count; i++) {
                int t = random.nextInt(6); boolean answer = random.nextBoolean();
                totals[t]++; if (answer) correct[t]++;
                attempts.add(new PracticeHistory.Attempt(PracticeHistory.TOPICS.get(t).id(), "C exercise " + i, answer));
            }
            var mastery = SkillMastery.calculateMastery(attempts, PracticeHistory.TOPICS);
            for (int t = 0; t < 6; t++) {
                var m = mastery.get(PracticeHistory.TOPICS.get(t).id());
                check(m.attemptCount() == totals[t] && m.correctCount() == correct[t], "Varied student counts");
                check(totals[t] == 0 ? m.score().isEmpty()
                        : Math.abs(m.score().orElseThrow() - 100.0 * correct[t] / totals[t]) < 1e-10, "Varied student score");
            }
            var baseline = SkillMastery.calculateMastery(attempts.subList(0, count / 2), PracticeHistory.TOPICS);
            var data = new PracticeHistory.SavedData(attempts, baseline);
            PracticeHistory.save(data, save);
            check(PracticeHistory.load(save).equals(data), "Varied student persistence");
        }
        Files.deleteIfExists(save);
        System.out.println("PASS: 50 reproducible varied student histories, scores and baseline round trips");
    }
    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("cp-compass-test-");
        Path save = dir.resolve("student.save");
        try {
            Main app = new Main(save);
            String out = console(app, "1\n2\n0\n0\n");
            check(out.contains("Overall accuracy: N/A"), "New student accuracy");
            check(out.contains("No attempts yet"), "Empty history");
            check(out.lines().filter(l -> l.contains("Unassessed")).count() == 6, "Six unassessed topics");
            System.out.println("PASS: new student sees empty history and N/A, not zero mastery");

            out = console(app, "hello\n-1\n99\n1x\n" + "9".repeat(200) + "\n3\n1\n0\n");
            check(out.split("Enter a number from 0 to 9", -1).length - 1 == 5, "Invalid menu input recovery");
            check(out.contains("33.3% (8/24 correct)"), "Weighted overall accuracy");
            int[] correct = {1, 1, 0, 3, 2, 1};
            check(app.attempts().size() == 24, "24 demo attempts");
            for (int i = 0; i < 6; i++) {
                String id = PracticeHistory.TOPICS.get(i).id();
                SkillMastery.Mastery m = app.mastery().get(id);
                check(m.attemptCount() == 4 && m.correctCount() == correct[i], "Counts for " + id);
                check(m.score().orElseThrow() == correct[i] * 25.0, "Score for " + id);
                out = console(app, "2\n" + (i + 1) + "\n0\n");
                List<String> rows = out.lines().filter(l -> l.matches(".*\\| (Correct|Incorrect)$")).toList();
                check(rows.size() == 4 && rows.stream().allMatch(l -> l.startsWith(id)), "Student filter " + id);
            }
            check(console(app, "2\n0\n0\n").lines().filter(l -> l.matches(".*\\| (Correct|Incorrect)$")).count() == 24,
                    "Student all-topic history");
            System.out.println("PASS: student loads demo, correct counts and scores, all six topic filters");

            Map<String, SkillMastery.Mastery> baseline = app.baselineMastery();
            app.completeQuiz(List.of(new PracticeHistory.Attempt("binary-search", "C: find array target", true)));
            check(app.mastery().get("binary-search").score().orElseThrow() == 20.0, "Student improves from 0 to 20%");
            check(app.baselineMastery().equals(baseline), "Baseline unchanged after quiz");
            Main restarted = new Main(save); restarted.restore();
            check(restarted.attempts().equals(app.attempts()) && restarted.baselineMastery().equals(baseline), "Restart persistence");
            System.out.println("PASS: C quiz result improves mastery, preserves baseline and survives restart");

            out = console(app, "8\n0\n3\n5\n6\n7\n9\n0\n");
            check(app.selectedQuizTopic().equals("binary-search"), "Student selects C quiz topic");
            check(out.split("Placeholder:", -1).length - 1 == 4, "Teammate placeholders");
            console(app, "4\n1\n0\n");
            check(!Files.exists(save) && app.attempts().isEmpty() && app.baselineMastery().isEmpty()
                    && app.selectedQuizTopic() == null, "Reset removes all state and file");
            check(console(new Main(save), "1\n0\n").contains("Overall accuracy: N/A"), "Restart after reset");
            console(app, "4\n0\n"); console(app, ""); console(app, "2\n"); console(app, "8\n");
            app.completeQuiz(List.of(new PracticeHistory.Attempt("arrays", "C: find maximum", false)));
            check(app.mastery().get("arrays").score().orElseThrow() == 0, "Incorrect answer is assessed zero");
            app.completeQuiz(List.of(new PracticeHistory.Attempt("arrays", "C: reverse array", true)));
            check(app.mastery().get("arrays").score().orElseThrow() == 50, "Student second answer gives 50%");
            check(app.baselineMastery().isEmpty(), "No invented baseline for new student");
            System.out.println("PASS: topic selection, reset, EOF and new student's incorrect/correct answer sequence");

            rejects(() -> new PracticeHistory.Attempt("unknown", "C problem", true), "Invalid topic");
            for (String title : new String[]{"", " ", "bad\ntitle", "x".repeat(121)})
                rejects(() -> new PracticeHistory.Attempt("arrays", title, true), "Invalid title");
            PracticeHistory.Attempt valid = new PracticeHistory.Attempt("arrays", "x".repeat(120), true);
            rejects(() -> app.completeQuiz(Arrays.asList(valid, null)), "Atomic batch rejection");
            check(app.attempts().size() == 2, "Invalid batch leaves state unchanged");
            List<PracticeHistory.Attempt> full = Collections.nCopies(1000, valid);
            check(PracticeHistory.appendAttempts(List.of(), full).size() == 1000, "Capacity boundary");
            rejects(() -> PracticeHistory.appendAttempts(full, List.of(valid)), "Capacity overflow");
            rejects(() -> PracticeHistory.filter(app.attempts(), "unknown"), "Invalid filter");
            check(new SkillMastery.Mastery(100, 49).status().equals("Needs practice"), "Below 50 threshold");
            check(new SkillMastery.Mastery(100, 50).status().equals("Developing"), "50 threshold");
            check(new SkillMastery.Mastery(100, 74).status().equals("Developing"), "Below 75 threshold");
            check(new SkillMastery.Mastery(100, 75).status().equals("Strong"), "75 threshold");
            PracticeHistory.save(new PracticeHistory.SavedData(full, Map.of()), save);
            check(PracticeHistory.load(save).attempts().equals(full), "Maximum capacity save/load");
            byte[] good = Files.readAllBytes(save);
            Files.write(save, Arrays.copyOf(good, good.length - 1));
            rejects(() -> PracticeHistory.load(save), "Truncated save");
            Files.write(save, good); Files.write(save, new byte[]{42}, StandardOpenOption.APPEND);
            rejects(() -> PracticeHistory.load(save), "Trailing junk");
            Files.writeString(save, "corrupted");
            check(console(new Main(save), "1\n0\n").contains("invalid or unreadable"), "Corrupt file friendly error");
            check(Files.readString(save).equals("corrupted"), "Corrupt file preserved");
            try (DataOutputStream data = new DataOutputStream(Files.newOutputStream(save))) {
                data.writeUTF("CP_COMPASS_JAVA_1"); data.writeInt(Integer.MAX_VALUE);
            }
            rejects(() -> PracticeHistory.load(save), "Oversized count");
            rejects(() -> new PracticeHistory.SavedData(app.attempts(), baseline), "Inconsistent baseline");
            Main blocked = new Main(dir.resolve("missing").resolve("student.save"));
            rejects(blocked::loadDemo, "Saving error");
            check(blocked.attempts().isEmpty(), "Failed save does not change state");
            app.reset();
            integrationRegressionTests(save);
            sideEffectTests(save);
            persistenceEdgeTests(save);
            variedStudentTests(save);
            System.out.println("PASS: validation, capacity, thresholds, corrupt saves and file failures");
            System.out.println("All " + checks + " checks passed.");
        } finally {
            Files.deleteIfExists(save); Files.deleteIfExists(dir);
        }
    }
}
