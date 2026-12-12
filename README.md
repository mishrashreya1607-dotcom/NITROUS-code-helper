# CP Compass

Three Java features help beginners choose what to study, practise C, and simplify their programs. They run with JDK 17 or newer and use only the Java standard library.

## Choose what to study

Give `LearningPath.generatePath(scores, topics)` your latest whole-number percentages. For example, if loops is 0%, conditions is 69%, and variables has no score, the first three steps are a variables diagnostic, conditions practice, and loops practice. Loops uses conditions, and conditions uses variables.

The planner starts with the lowest assessed scores, breaks ties by course order, and visits prerequisites first. Missing scores get diagnostic quizzes. Each step includes a topic ID and a reason. Call the planner again when scores change. For a nonempty course, an empty path means every topic reached 70%. Invalid prerequisites and cycles produce an exception with the offending ID.

## Take a short quiz

Choose variables, conditions, loops, arrays, strings, or functions. Each quiz contains three C questions. Send each question ID with the index of the chosen option (0 through 3). Submit all three together to receive a rounded percentage, the correct answers, and explanations. The completion callback receives three uniquely identified answer records once. Use `selectTopic` to switch quizzes.

Under **Practice score change**, compare each topic before and after practice. Going from 40% to 67% gives +27 percentage points. A missing score displays as “Not assessed”.

## Integration example

Inside a Java method, with `import java.util.*;`:

```java
var session = new CompassSession(Map.of("variables", 40));
var first = session.progress().path().get(0);
var questions = session.practise(first.topicId());
var feedback = session.submit(Map.of("variables-1", 0, "variables-2", 1, "variables-3", 0),
    "int positive(int x) { if (x > 0) return 1; else return 0; }");
System.out.println(feedback.quiz().percent());
feedback.suggestions().forEach(System.out::println);
System.out.println(PracticeQuiz.COMPARISON_TITLE);
feedback.progress().changes().forEach(row -> System.out.println(row.display()));
var nextPath = feedback.progress().path();
```

Keep one CompassSession per learner. On Practise, call practise with the chosen topic ID. Send the answers and C source together to submit (use an empty string for quiz-only practice). The latest quiz percentage becomes that topic's practice score. Source suggestions are feedback and do not affect the score. Show completion when progress().complete() is true. Use retry() for a fresh quiz on the same topic. Keep answer keys on the Java side until submission. The session keeps progress in memory.

## Review a C program

Pass the entire file as a string to `CodeReview.review(source)`, or run `java -cp build CodeReview student.c` after compiling below. Each suggestion gives the original line range, an edit to consider, and the reason. The reviewer reads the submitted code without executing or editing it.

For example, five consecutive `puts("Hello");` statements can become one counted loop with the same output. An if/else that returns 1 for true and 0 for false can directly return `!!(condition)`. Double negation matters here: if the condition evaluates to 7, the original function returns 1.

These two rules reduce duplication or branching in ordinary C source. The reviewer does not expand macros, prove correctness, or measure speed. After editing, rerun your C tests and compare the output.

## Run the student tests

```sh
javac --release 17 -d build LearningPath.java PracticeQuiz.java CodeReview.java CompassSession.java StudentTest.java
java -cp build StudentTest
```
