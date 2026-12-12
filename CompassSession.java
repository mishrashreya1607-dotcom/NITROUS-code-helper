import java.util.*;

public final class CompassSession {
    public record QuestionPrompt(String id, String topicId, String title, List<String> options) {}
    public record Progress(List<LearningPath.PathStep> path, List<PracticeQuiz.Change> changes,
                           boolean complete) {}
    public record Feedback(PracticeQuiz.Result quiz, List<CodeReview.Suggestion> suggestions,
                           Progress progress) {}

    private final Map<String,Integer> baseline;
    private final Map<String,Integer> current;
    private final List<PracticeQuiz.Attempt> history = new ArrayList<>();
    private PracticeQuiz quiz;
    private String selected;

    public CompassSession(Map<String,Integer> scores) {
        baseline = new HashMap<>(scores);
        current = new HashMap<>(baseline);
        var path = progress().path();
        selected = path.isEmpty() ? LearningPath.TOPICS.get(0).id() : path.get(0).topicId();
        quiz = new PracticeQuiz(selected, PracticeQuiz.QUESTIONS, history::addAll);
    }

    public synchronized Progress progress() {
        var path = LearningPath.generatePath(current, LearningPath.TOPICS);
        return new Progress(path, PracticeQuiz.compare(baseline, current, LearningPath.TOPICS), path.isEmpty());
    }

    public synchronized List<QuestionPrompt> practise(String topicId) {
        quiz.selectTopic(topicId);
        selected = topicId;
        return prompts();
    }

    public synchronized Feedback submit(Map<String,Integer> answers, String cSource) {
        var suggestions = CodeReview.review(Objects.requireNonNull(cSource, "Supply C source or an empty string"));
        var result = quiz.submit(answers);
        current.put(selected, result.percent());
        return new Feedback(result, suggestions, progress());
    }

    public synchronized List<QuestionPrompt> retry() {
        quiz = new PracticeQuiz(selected, PracticeQuiz.QUESTIONS, history::addAll);
        return prompts();
    }

    private List<QuestionPrompt> prompts() {
        return quiz.questions().stream().map(question -> new QuestionPrompt(
            question.id(), question.topicId(), question.title(), question.options())).toList();
    }

    public synchronized List<PracticeQuiz.Attempt> attempts() { return List.copyOf(history); }
}
