import java.util.*;
import java.util.function.Consumer;

public final class PracticeQuiz {
    public record Question(String id, String topicId, String title, List<String> options,
                           int correctIndex, String explanation) {
        public Question {
            options = List.copyOf(options);
            if (options.size() != 4 || correctIndex < 0 || correctIndex >= 4)
                throw new IllegalArgumentException("Invalid options for " + id);
        }
    }
    public record Attempt(UUID id, String topicId, String questionId, int choice, boolean correct) {}
    public record Result(int correct, int percent, List<Attempt> attempts, List<String> explanations) {}
    public record Change(String topicId, Integer before, Integer after, Integer points) {
        public String display() {
            return topicId + ": " + score(before) + " -> " + score(after) + " (" +
                (points == null ? "Not assessed" : (points > 0 ? "+" : "") + points + " pp") + ")";
        }
        private static String score(Integer value) { return value == null ? "Not assessed" : value + "%"; }
    }
    public static final String COMPARISON_TITLE = "Practice score change";
    static Question q(String topic, int number, String title, int answer, String why, String... options) {
        return new Question(topic + "-" + number, topic, title, List.of(options), answer, why);
    }
    public static final List<Question> QUESTIONS = List.of(
        q("variables",1,"Which type stores a whole number?",0,"int represents integers.","int","void","float","double"),
        q("variables",2,"What is 7 / 2 with int operands?",1,"Integer division discards the fractional part.","3.5","3","4","0"),
        q("variables",3,"Which statement sets x to 5?",2,"The assignment operator stores a value.","x == 5;","5 = x;","x = 5;","x != 5;"),
        q("conditions",1,"Which operator tests equality?",1,"Two equals signs compare values.","=","==","!=","+="),
        q("conditions",2,"When does if (x) enter its body?",2,"C treats every nonzero value as true.","Only if x is 1","Only if x is positive","When x is nonzero","When x is zero"),
        q("conditions",3,"Which operator means logical AND?",0,"Both operands must be true for && to return 1.","&&","||","!","|"),
        q("loops",1,"How often does for (int i=0; i<3; i++) run its body without a break?",2,"The body runs for 0, 1 and 2.","1","2","3","4"),
        q("loops",2,"Which loop checks its condition after its body?",1,"A do-while executes its body at least once.","while","do-while","for","if"),
        q("loops",3,"What does break do directly inside a loop?",3,"Control continues after the nearest enclosing loop.","Restarts it","Skips one statement","Exits the program","Exits the loop"),
        q("arrays",1,"What is the first index of a C array?",0,"Array indexing starts at zero.","0","1","-1","Depends on size"),
        q("arrays",2,"Which is the last valid index of int a[5]?",2,"Five elements occupy indices 0 through 4.","5","6","4","3"),
        q("arrays",3,"What is a[1] for int a[]={2,4,6}?",1,"Index 1 selects the second element.","2","4","6","1"),
        q("strings",1,"Which byte ends a C string?",0,"The terminating null character has value zero.","Zero","Space","Newline","A digit 0"),
        q("strings",2,"How many bytes are in char s[]=\"cat\"?",2,"Three letters and the terminator occupy four bytes.","2","3","4","5"),
        q("strings",3,"What is strlen(\"hi\")?",1,"strlen counts characters before the terminator.","1","2","3","4"),
        q("functions",1,"What does return 3; do in an int function?",1,"return sends the value back to the caller.","Prints 3","Returns 3","Calls main","Declares an integer"),
        q("functions",2,"Which return type means no value?",3,"A void function returns no value.","char","float","int","void"),
        q("functions",3,"For int twice(int x){return x+x;} what is twice(4)?",2,"The parameter receives 4 and the function returns 4+4.","2","4","8","16"));

    private final List<Question> bank;
    private final Consumer<List<Attempt>> onComplete;
    private List<Question> active;
    private boolean submitted;

    public PracticeQuiz(String topicId, List<Question> bank, Consumer<List<Attempt>> onComplete) {
        this.bank = List.copyOf(bank);
        this.onComplete = Objects.requireNonNull(onComplete);
        selectTopic(topicId);
    }
    public synchronized void selectTopic(String topicId) {
        if (active != null && active.get(0).topicId().equals(topicId)) return;
        var selected = bank.stream().filter(question -> question.topicId().equals(topicId)).toList();
        if (selected.size() != 3 || selected.stream().map(Question::id).distinct().count() != 3)
            throw new IllegalArgumentException("Expected three distinct questions for " + topicId);
        active = selected;
        submitted = false;
    }
    public synchronized List<Question> questions() { return active; }
    public synchronized Result submit(Map<String,Integer> answers) {
        if (submitted) throw new IllegalStateException("Quiz already submitted");
        if (answers == null || answers.size() != active.size())
            throw new IllegalArgumentException("Submit exactly one answer per question in the selected topic");
        List<Attempt> attempts = new ArrayList<>();
        int correct = 0;
        for (Question question : active) {
            Integer choice = answers.get(question.id());
            if (choice == null || choice < 0 || choice >= 4)
                throw new IllegalArgumentException("Choose an option for " + question.id());
            boolean right = choice == question.correctIndex();
            if (right) correct++;
            attempts.add(new Attempt(UUID.randomUUID(), question.topicId(), question.id(), choice, right));
        }
        var result = new Result(correct, Math.round(correct * 100f / active.size()), List.copyOf(attempts),
            active.stream().map(question -> question.options().get(question.correctIndex()) + ": " + question.explanation()).toList());
        submitted = true;
        onComplete.accept(result.attempts());
        return result;
    }
    public static List<Change> compare(Map<String,Integer> before, Map<String,Integer> after,
                                       List<LearningPath.Topic> topics) {
        return topics.stream().map(topic -> {
            Integer baseline = before.get(topic.id()), current = after.get(topic.id());
            return new Change(topic.id(), baseline, current,
                baseline == null || current == null ? null : current - baseline);
        }).toList();
    }
}

