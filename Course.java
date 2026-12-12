import java.util.*;
class Course {
    static final List<LearningPath.Topic> topics = PracticeHistory.ALL.stream()
        .map(t -> new LearningPath.Topic(t.id(), t.prerequisites())).toList();
    static final List<PracticeQuiz.Question> bank = questions();
    static List<PracticeQuiz.Question> questions() {
        var b = new ArrayList<>(PracticeQuiz.QUESTIONS);
        b.add(PracticeQuiz.q("sorting",1,"Which pair is out of ascending order?",1,"9 is greater than 2.","1,2","9,2","3,4","0,8"));
        b.add(PracticeQuiz.q("sorting",2,"Which sort repeatedly swaps adjacent out-of-order elements?",0,"Bubble sort compares neighbors.","Bubble","Selection","Merge","Counting"));
        b.add(PracticeQuiz.q("sorting",3,"After sorting {7,2,4} in ascending order, what is a[1]?",2,"The order is 2,4,7.","2","7","4","1"));
        b.add(PracticeQuiz.q("binary-search",1,"What does standard binary search require?",2,"Ordering allows discarding half.","Odd length","Unique values","Sorted data","Positive values"));
        b.add(PracticeQuiz.q("binary-search",2,"For low=0 and high=6, what is the middle index?",1,"(0+6)/2 is 3.","2","3","4","6"));
        b.add(PracticeQuiz.q("binary-search",3,"In ascending order, if a[mid] < target, where next?",0,"All earlier values are too small.","Right half","Left half","Stop","Same index"));
        b.add(PracticeQuiz.q("recursion",1,"What stops recursive calls?",1,"A base case returns directly.","Loop","Base case","Header","Pointer"));
        b.add(PracticeQuiz.q("recursion",2,"What does factorial(4) return?",2,"4 times 3 times 2 times 1.","4","12","24","16"));
        b.add(PracticeQuiz.q("recursion",3,"Which call moves positive n toward zero?",0,"Subtract one each time.","f(n-1)","f(n)","f(n+1)","f(n*2)"));
        b.add(PracticeQuiz.q("trees",1,"Which node has no parent in a rooted tree?",2,"The root starts the tree.","Child","Sibling","Root","Edge"));
        b.add(PracticeQuiz.q("trees",2,"Maximum children per binary tree node?",1,"Left and right children.","1","2","3","4"));
        b.add(PracticeQuiz.q("trees",3,"Access left through a valid struct Node *p",0,"Arrow accesses a member through a pointer.","p->left","p.left","p:left","p#left"));
        b.add(PracticeQuiz.q("tree-dfs",1,"When does preorder visit the root?",0,"Root comes before both children.","First","Last","Never","After left"));
        b.add(PracticeQuiz.q("tree-dfs",2,"Which traversal visits left, root, right?",1,"Inorder places root between subtrees.","Preorder","Inorder","Postorder","Level order"));
        b.add(PracticeQuiz.q("tree-dfs",3,"Which structure simulates recursive DFS?",2,"Calls return in last-in first-out order.","Queue","Counter","Stack","Heap"));
        return List.copyOf(b);
    }
    static Map<String,Integer> scores(Map<String,SkillMastery.Mastery> data) {
        Map<String,Integer> result = new HashMap<>();
        data.forEach((id,m) -> m.score().ifPresent(v -> result.put(id,(int)v)));
        return result;
    }
    static PracticeQuiz.Result submit(Main app,String id,Map<String,Integer> answers) throws java.io.IOException {
        var quiz = new PracticeQuiz(id,bank, ignored -> {});
        var result = quiz.submit(answers);
        var batch = new ArrayList<PracticeHistory.Attempt>();
        for(int i=0;i<quiz.questions().size();i++)
            batch.add(new PracticeHistory.Attempt(id,quiz.questions().get(i).title(),result.attempts().get(i).correct()));
        app.completeQuiz(batch);
        return result;
    }
}
