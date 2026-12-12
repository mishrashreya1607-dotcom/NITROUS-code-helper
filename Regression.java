import java.util.*;

public class Regression {
    static final String[] ids = {"arrays","sorting","binary-search","recursion","trees","tree-dfs"};
    static final String[] labels = {"Arrays","Sorting","Binary Search","Recursion","Trees","Tree DFS"};
    static int cases;

    static void verify(Map<String,Integer> scores) {
        var gaps = CPCompass.detectGaps(scores, CPCompass.TOPICS);
        var graph = CPCompass.skillGraph(scores, false, false);
        var advice = CPCompass.gapAnalysis(scores);
        int found = 0, next = -1;
        for (int i=0; i<6; i++) {
            int score = scores.getOrDefault(ids[i], -1);
            String value = score < 0 || score > 100 ? "Not assessed" : score+"%";
            if (!graph.contains("["+labels[i]+" "+value+"]")) throw new AssertionError(scores);
            if (score < 0 || score >= 70) continue;
            var weak = new ArrayList<String>();
            var pending = new ArrayList<String>();
            // Each chain has three topics. Compare directly against earlier positions.
            for (int j=i-i%3; j<i; j++) {
                int p = scores.getOrDefault(ids[j], -1);
                if (p<0 || p>100) pending.add(ids[j]);
                else if (p<70) weak.add(ids[j]);
                else continue;
                if (next<0) next=j;
            }
            if (next<0) next=i;
            if (weak.isEmpty() && pending.isEmpty()) continue;
            var gap = gaps.get(found++);
            if (!gap.topicId().equals(ids[i]) || !gap.weakPrerequisiteIds().equals(weak)
                || !gap.unassessedPrerequisiteIds().equals(pending)
                || !gap.explanation().startsWith(labels[i]+" is at "+score+"%.")
                || !advice.contains(gap.explanation())) throw new AssertionError(scores);
        }
        if (found!=gaps.size() || (next>=0 && !advice.contains("Next C exercise ("+labels[next]+")"))
            || (next<0 && advice.contains("Next C exercise"))) throw new AssertionError(scores);
        cases++;
    }

    public static void main(String[] args) {
        int[] values = {-1,0,69,70,100,101};
        for (int n=0;n<46656;n++) {
            var scores = new HashMap<String,Integer>();
            int code=n;
            for (String id : ids) {
                int v = values[code%6];
                if (v!=-1) scores.put(id,v);
                code/=6;
            }
            verify(Map.copyOf(scores));
        }
        for (String id : ids) {
            var scores = new HashMap<String,Integer>();
            for (String key : ids) scores.put(key,0);
            for (int v=0;v<=100;v++) {
                scores.put(id,v);
                verify(scores);
            }
        }
        System.out.println(cases+" score scenarios passed");
    }
}
