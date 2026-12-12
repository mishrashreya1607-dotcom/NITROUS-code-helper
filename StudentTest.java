import java.util.*;

public class StudentTest {
    static void checkStudentFields(Object question) {
        var fields = Arrays.stream(question.getClass().getRecordComponents())
            .map(field -> field.getName()).toList();
        check(fields.equals(List.of("id", "topicId", "title", "options")), "Only student-facing question fields");
    }
    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        var topics = LearningPath.TOPICS;
        var scores = Map.of("loops", 0, "conditions", 69);
        var path = LearningPath.generatePath(scores, topics);
        check(path.stream().map(LearningPath.PathStep::topicId).toList()
            .equals(List.of("variables", "conditions", "loops")), "Learn prerequisites first");
        check(path.get(0).diagnostic() && path.get(1).reason().contains("69%"), "Explain the path");
        check(path.equals(LearningPath.generatePath(scores, topics)), "Repeatable path");
        var demo = LearningPath.generatePath(Map.of("variables", 40, "conditions", 80, "loops", 25), topics);
        String reason = demo.get(0).reason();
        check(demo.get(0).topicId().equals("variables") && reason.contains("conditions")
            && reason.contains("loops") && reason.contains("25%"), "Explain the prerequisite chain to the learner's target");
        var strong = new HashMap<String,Integer>();
        topics.forEach(topic -> strong.put(topic.id(), 70));
        check(LearningPath.generatePath(strong, topics).isEmpty(), "70 counts as strong");
        check(LearningPath.generatePath(Map.of(), List.of()).isEmpty(), "Empty course");
        try {
            LearningPath.generatePath(Map.of(), List.of(new LearningPath.Topic("loop", List.of("loop"))));
            throw new AssertionError("Cycle accepted");
        } catch (IllegalArgumentException expected) {}
        var submissions = new ArrayList<List<PracticeQuiz.Attempt>>();
        var quiz = new PracticeQuiz("variables", PracticeQuiz.QUESTIONS, submissions::add);
        check(PracticeQuiz.QUESTIONS.size() == 18, "18 questions");
        for (var topic : topics) {
            quiz.selectTopic(topic.id());
            check(quiz.questions().size() == 3, "Three questions per topic");
        }
        quiz.selectTopic("variables");
        try {
            quiz.submit(Map.of("variables-1", 0));
            throw new AssertionError("Incomplete quiz accepted");
        } catch (IllegalArgumentException expected) {}
        var result = quiz.submit(Map.of("variables-1", 0, "variables-2", 1, "variables-3", 0));
        check(result.percent() == 67 && result.explanations().size() == 3, "Two out of three");
        check(result.attempts().stream().map(PracticeQuiz.Attempt::id).distinct().count() == 3, "Unique attempts");
        try {
            quiz.submit(Map.of());
            throw new AssertionError("Repeat accepted");
        } catch (IllegalStateException expected) {}
        check(submissions.size() == 1, "Save once");
        quiz.selectTopic("loops");
        quiz.submit(Map.of("loops-1", 2, "loops-2", 1, "loops-3", 3));
        check(submissions.size() == 2, "New topic is ready");
        var changes = PracticeQuiz.compare(Map.of("variables", 0, "conditions", 100, "loops", 70),
            Map.of("variables", 67, "conditions", 90, "loops", 70), topics);
        check(changes.get(0).points() == 67 && changes.get(1).points() == -10 &&
            changes.get(2).points() == 0 && changes.get(3).display().contains("Not assessed"), "Score changes");
        String print = "puts(\"Hello\");\n";
        String program = "int main(void) {\n" + print.repeat(5)
            + "if ((7 > 2)) { return 1; } else { return 0; }\n}";
        var hints = CodeReview.review(program);
        check(hints.size() == 2 && hints.get(0).firstLine() == 2 &&
            hints.get(0).lastLine() == 6 && hints.get(0).action().contains("5 iterations"),
            "Replace five identical print statements with a loop");
        check(hints.get(1).firstLine() == 7 && hints.get(1).action().contains("!!"),
            "Return a C truth value directly");
        check(CodeReview.review("/*\n" + program + "\n*/").isEmpty(), "Ignore commented examples");
        check(CodeReview.review("#define LIMIT 3 /*\nif (ready) return 1; else return 0;\n*/\n")
            .isEmpty(), "Ignore block comments beginning in directives");
        String macros = "/* header */ #define CHECK(x) if (x) return 1; else return 0;\n"
            + "#define TEXT \"/*\"\n#define NEXT(x) \\\nif (x) return 1; else return 0;\n";
        var afterMacros = CodeReview.review(macros + "int ok(int x){if(x)return 1;else return 0;}");
        check(afterMacros.size() == 1 && afterMacros.get(0).firstLine() == 5,
            "Skip macro bodies and preserve the next function's line number");
        var digraph = CodeReview.review("%:define CHECK(x) if (x) return 1; else return 0;\n"
            + "int odd(int x){if(x % 2)return 1;else return 0;}");
        check(digraph.size() == 1 && digraph.get(0).firstLine() == 2,
            "Skip alternate directive spelling while reviewing modulo expressions");
        check(CodeReview.review("/\\\n*\n" + program + "\n*/").isEmpty(), "Ignore a continued C comment opener");
        var continued = CodeReview.review("int main(void) {\r\npu\\\r\nts(\"Hello\");\r\n" + print.repeat(2) + "}");
        check(continued.size() == 1 && continued.get(0).firstLine() == 2 &&
            continued.get(0).lastLine() == 5, "Keep physical line numbers after a continuation");
        check(CodeReview.review("if (ready) " + print.repeat(3)).isEmpty(), "Keep conditional output separate");
        check(CodeReview.review("if (x) return 5; else return 0;").isEmpty(), "Preserve non-boolean returns");
        var baseline = new HashMap<>(strong);
        baseline.put("variables", null);
        var session = new CompassSession(baseline);
        var first = session.progress().path().get(0);
        check(first.diagnostic() && session.practise(first.topicId()).size() == 3, "Start recommended diagnostic");
        var prompts = session.practise(first.topicId());
        prompts.forEach(StudentTest::checkStudentFields);
        check(prompts.get(0).id().equals("variables-1") && prompts.get(0).options().size() == 4,
            "Preserve question ID and answer choices");
        var answers = Map.of("variables-1", 0, "variables-2", 1, "variables-3", 0);
        try {
            session.submit(Map.of(), program);
            throw new AssertionError("Incomplete session submission accepted");
        } catch (IllegalArgumentException expected) {}
        check(session.attempts().isEmpty() && session.progress().path().get(0).diagnostic(), "Failed quiz preserves progress");
        var feedback = session.submit(answers, program);
        check(feedback.quiz().percent() == 67 && feedback.suggestions().equals(hints), "Quiz and C feedback together");
        check(!feedback.progress().path().get(0).diagnostic() && feedback.progress().changes().get(0).after() == 67,
            "Score updates path and comparison");
        try {
            session.submit(answers, program);
            throw new AssertionError("Duplicate session submission accepted");
        } catch (IllegalStateException expected) {}
        check(session.attempts().size() == 3, "Duplicate preserves history");
        var retryPrompts = session.retry();
        retryPrompts.forEach(StudentTest::checkStudentFields);
        check(retryPrompts.equals(prompts), "Retry shows the same student questions");
        var finished = session.submit(Map.of("variables-1", 0, "variables-2", 1, "variables-3", 2), "");
        check(finished.progress().complete() && finished.progress().path().isEmpty(), "Retry completes the course");
        check(finished.progress().changes().get(0).before() == null && session.attempts().size() == 6,
            "Keep the original baseline and both quizzes");
        session.practise("loops");
        var loopAnswers = Map.of("loops-1", 2, "loops-2", 1, "loops-3", 3);
        var mixedAnswers = new HashMap<>(loopAnswers);
        mixedAnswers.put("variables-1", 0);
        var beforeSwitchSubmission = session.progress();
        try {
            session.submit(mixedAnswers, program);
            throw new AssertionError("Accepted leftover answer from previous topic");
        } catch (IllegalArgumentException expected) {}
        check(session.progress().equals(beforeSwitchSubmission) && session.attempts().size() == 6,
            "Rejected mixed answers leave scores and history intact");
        var loopFeedback = session.submit(loopAnswers, program);
        check(loopFeedback.quiz().percent() == 100 && loopFeedback.suggestions().equals(hints)
            && session.attempts().size() == 9, "Corrected answers still submit after switching topics");
        System.out.println("Student tests passed.");
    }
}
