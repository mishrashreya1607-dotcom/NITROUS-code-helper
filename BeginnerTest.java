import java.util.*;

public class BeginnerTest {
    static int checks;
    static void check(boolean ok, String scenario) {
        if (!ok) throw new AssertionError(scenario);
        checks++;
    }
    public static void main(String[] args) {
        var scores = new HashMap<String,Integer>();
        check(CPCompass.gapAnalysis(scores).contains("first score"), "New learner");
        scores.put("arrays", 0);
        check(CPCompass.skillGraph(scores,false,false).contains("[Arrays 0%]"), "Zero is assessed");
        check(CPCompass.gapAnalysis(scores).contains("largest"), "First failed array exercise needs a next step");
        scores.put("binary-search", 0);
        var gap = CPCompass.detectGaps(scores, CPCompass.TOPICS).get(0);
        check(gap.weakPrerequisiteIds().equals(List.of("arrays")), "Weak arrays");
        check(gap.unassessedPrerequisiteIds().equals(List.of("sorting")), "Skipped sorting");
        scores.put("sorting", 69);
        check(CPCompass.detectGaps(scores,CPCompass.TOPICS).get(1).weakPrerequisiteIds()
            .equals(List.of("arrays","sorting")), "Two weak foundations");
        scores.put("sorting", 70);
        check(CPCompass.detectGaps(scores,CPCompass.TOPICS).get(0).weakPrerequisiteIds()
            .equals(List.of("arrays")), "Keep checking beyond mastered sorting");
        scores.put("arrays",100);
        check(CPCompass.gapAnalysis(scores).contains("Binary Search"), "Retry search after mastering prerequisites");
        scores.put("binary-search",70);
        check(CPCompass.detectGaps(scores,CPCompass.TOPICS).isEmpty(), "Successful retry clears warnings");
        check(!CPCompass.gapAnalysis(scores).contains("retry"), "Clear stale advice");
        scores.put("tree-dfs", 10);
        check(CPCompass.detectGaps(scores,CPCompass.TOPICS).get(0).unassessedPrerequisiteIds()
            .equals(List.of("recursion","trees")), "Skipped tree foundations");
        for (String id : List.of("arrays","sorting","binary-search","recursion","trees","tree-dfs")) {
            check(CPCompass.gapAnalysis(Map.of(id,0)).contains("C exercise"), "C exercise for "+id);
        }
        System.out.println(checks+" beginner checks passed");
    }
}
