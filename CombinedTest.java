import java.nio.file.*;
import java.util.*;
public class CombinedTest {
    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("compass");
        Path path=dir.resolve("demo.save");
        Main app=new Main(path);
        app.loadDemo();
        var baseline=app.baselineMastery();
        for(var t:Course.topics){
            var answers=new HashMap<String,Integer>();
            for(var q:Course.bank) if(q.topicId().equals(t.id())) answers.put(q.id(),q.correctIndex());
            if(answers.size()!=3 || Course.submit(app,t.id(),answers).correct()!=3) throw new AssertionError(t.id());
        }
        Main reopened=new Main(path);
        reopened.restore();
        if(reopened.attempts().size()!=57 || !baseline.equals(reopened.baselineMastery()) ||
           !app.attempts().equals(reopened.attempts()) || reopened.mastery().size()!=11) throw new AssertionError();
        var scores=Course.scores(reopened.mastery());
        LearningPath.generatePath(scores,Course.topics);
        CPCompass.gapAnalysis(scores);
        if(PracticeQuiz.compare(Course.scores(baseline),scores,Course.topics).size()!=11) throw new AssertionError();
        reopened.reset();
        Files.delete(dir);
        System.out.println("Passed: 11 quizzes, 33 answers, 57 saved attempts, baseline, restart, analysis and reset");
    }
}
