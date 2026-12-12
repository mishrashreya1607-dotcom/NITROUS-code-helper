# CP Compass: a Java application for students learning C

Students practise **C programming**. This project is implemented in **Java**, so
it integrates with the team's Java code. It is a numbered console menu, not a
website. These two features track answers and explain progress; they do not
compile, execute or automatically grade submitted C programs.

## What each file does

| File | Simple explanation |
| --- | --- |
| `PracticeHistory.java` | Stores C exercise results, filters history, and saves or loads student data. |
| `SkillMastery.java` | Counts correct answers and displays topic scores and progress. |
| `Main.java` | Connects both features and runs the numbered menu. |
| `TestCompass.java` | Automatically checks student journeys and error cases. |
| `.gitignore` | Keeps personal save files and compiled files out of GitHub. |

An **attempt** is one recorded answer. A **baseline** is a copy of the initial
scores, kept unchanged so a future feature can compare progress. A **record** is
a Java type that groups related values, such as a problem title and its result.

## Build and run (JDK 17 or later)

Open a terminal in this repository:

```sh
javac --release 17 -Xlint:all -Werror -d build Main.java PracticeHistory.java SkillMastery.java TestCompass.java
java -cp build Main
```

Use a JDK (which includes javac), not only a JRE. No libraries, Maven, network
connection or JavaScript are required. Java 17 is the compatibility target.

## Feature 1: practice history — PracticeHistory.java

An Attempt stores a topic ID, C problem title and a correct/incorrect result.
Choose **3 Load demo student**, then **2 Practice history**. Choose **0 All topics**
or one topic number to filter. The demo contains these example results:

| Topic ID | Correct / attempts | Score |
| --- | --- | --- |
| arrays | 1 / 4 | 25% |
| sorting | 1 / 4 | 25% |
| binary-search | 0 / 4 | 0% |
| recursion | 3 / 4 | 75% |
| trees | 2 / 4 | 50% |
| tree-dfs | 1 / 4 | 25% |

C exercises include array manipulation, sorting, recursion, trees using structs
and tree traversal. The 24 demo results are examples, not actual student grades.
Loading the demo replaces current attempts and saves a fresh starting baseline.

## Feature 2: skill mastery — SkillMastery.java

Choose **1 Dashboard**. The program calculates:

`score = 100.0 * correct answers / attempt count`

For example, 3 correct answers in 4 attempts means 75%. Each topic shows its score,
attempt count, status and a 20-character progress bar. Each filled character
represents 5 percentage points, rounded down.

- No attempts: **Unassessed / N/A**, represented by an empty OptionalDouble.
- Below 50%: **Needs practice**.
- 50% to below 75%: **Developing**.
- 75% or higher: **Strong**.

Zero correct answers after attempting a problem is a real 0%, unlike an unassessed
topic. Overall accuracy uses all attempts, not an average of topic percentages.
The demo is **8 / 24 = 33.3%**. Labels describe practice accuracy, not proof of mastery.

## Student walkthrough

1. Run the program and choose 1: a new student sees N/A for every topic.
2. Choose 3: load the example student.
3. Choose 2, then 1: see the four C array exercises and their results.
4. Choose 1: compare the topic scores and overall accuracy.
5. Choose 8, then a topic: select a C quiz topic for future teammate integration.
6. Exit with 0 and run again: attempts and baseline are restored.
7. Choose 4: reset removes attempts, baseline, topic selection and the saved file.

The actual quiz is a placeholder. Automated tests simulate students submitting
results through the integration API; the menu does not yet ask quiz questions.

## Integration contract

- Main.java owns attempts, baselineMastery and selectedQuizTopic.
- PracticeHistory.Topic and PracticeHistory.Attempt are shared immutable records.
- PracticeHistory.TOPICS contains the six topic definitions.
- PracticeHistory.demoAttempts() creates the 24 sample records.
- SkillMastery.calculateMastery(attempts, topics) returns a map keyed by topic ID.
- Main.completeQuiz(results) validates and appends a result batch, saves it and
  leaves the baseline unchanged. Main.mastery() derives current scores.
- Main.baselineMastery() is empty until a baseline is loaded; never substitute
  current mastery for a missing baseline.
- Graph, gap analysis, learning path, quiz and progress comparison remain menu
  placeholders. No teammate feature files or algorithms are implemented.

Example call from a teammate's quiz after grading a student's C exercise:

```java
app.completeQuiz(List.of(
    new PracticeHistory.Attempt("binary-search", "C: find array target", true)
));
var updated = app.mastery();
var original = app.baselineMastery(); // unchanged
```

Quiz completion reads the saved history before appending. A fresh Main instance using the same save path preserves earlier attempts and the demo baseline. Here app is the Main instance used by the quiz. Handle IOException in the caller and
report saving failures. Invalid batches are rejected without partially appending.
A new student's first results can be recorded without loading the demo; their
baseline remains absent. Do not call loadDemo after a quiz, because it replaces data.

Capacity is 1,000 attempts. Titles must be nonblank, at most 120 Java characters,
and contain no control characters. Topic IDs must match TOPICS. Use the boolean
result supplied by the grading component; these features do not grade C code.

## Persistence and errors

Attempts and baseline are stored in cp_compass.save in the current working
directory. Run from the same directory each time. The versioned binary file is
validated when loaded; wrong formats, truncated files, invalid counts/results,
trailing junk and inconsistent baselines are rejected. Baselines must describe
an initial prefix of the attempt history. Topic selection is temporary.

Saving writes a temporary file before replacing the save file. Atomic replacement
is used when supported by the filesystem. The application updates in-memory state
only after saving succeeds. Reset rejects directories and clears state only after file deletion succeeds.
Invalid saved data is left untouched on startup; explicitly loading a demo or
resetting can replace/remove it. This is a single-user local demo, not a database
for concurrent writers. Save data and build artifacts are excluded from Git.

## Provisional team settings

The referenced shared instructions were not present in the repository. Confirm
prerequisites and status thresholds with teammates before final integration:

- Arrays and recursion: no prerequisites.
- Sorting: arrays.
- Binary search: sorting.
- Trees: recursion.
- Tree DFS: recursion and trees.

These assumptions are labelled in PracticeHistory.TOPICS and SkillMastery.status().
They can be changed there when the shared agreement is available.

## Run the tests

After compiling with the build command above:

```sh
java -cp build TestCompass
```

Verified locally with JDK 24.0.1 targeting Java 17: compilation with all lint
warnings treated as errors succeeded, and all **772 checks passed**. Execution
was tested on Windows; Java 17 bytecode was produced, but a Java 17 runtime and
other operating systems were not separately tested.

Tests use isolated temporary files and explicitly check results without requiring
Java's -ea flag. They exercise the real console as a student: empty history,
invalid menu entries, demo loading, every topic filter, all-topic history, quiz
topic selection, exit/EOF, restart and reset. API tests simulate a student first
getting a C answer wrong and then correct, plus a demo student improving binary
search while preserving the original baseline. Additional checks cover thresholds,
invalid batches, maximum capacity, malformed saves and file-write failures.

The expanded suite includes 50 reproducible student histories with independently
counted results, baseline save/load round trips, malformed numeric/result fields,
truncated restores, and failed save/reset operations. The 772 figure counts
assertions and expected rejections, not 772 separate student journeys. Additional regression checks cover immutable APIs, empty quiz batches, saved-byte preservation after capacity rejection, Unicode titles, locale-independent scores, weighted accuracy with unequal topic counts, and progress-bar boundaries.

### Bugs found and fixed during the second review

| Confirmed issue | Effect | Fix and regression test |
| --- | --- | --- |
| Topic prerequisites retained the caller's mutable list | Teammate code could accidentally change an existing topic's prerequisites | Copy prerequisites into an immutable list; test that clearing the caller's list leaves the topic unchanged |
| Restore retained a previous quiz topic | Reusing the application object could leave a stale selection after loading student data | Clear temporary quiz selection only after successful restore; test select then restore |
| Mastery only enforced the limit per topic | A direct integration call could calculate 1,001 total attempts spread across topics, although history permits only 1,000 | Validate total attempt count before calculating; test 1,000 array attempts plus one sorting attempt |

Each regression test was observed failing before its corresponding fix. The
expanded tests passed after the fixes. The original demo score remains 33.3%
because its specified results contain 8 correct answers out of 24; this is not a
program accuracy metric or a calculation bug.

Passing tests provide evidence for these scenarios, not a guarantee against every
possible bug or future integration change. Test again after connecting teammates'
components.
