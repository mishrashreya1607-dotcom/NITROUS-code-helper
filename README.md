The problem statement is problem statement-1
ADAPTIVE CP MASTERY AND LEARNING-path intelligence ENGINE
find why a coder struggles- and build the path to fix it 


# CP Compass

Practise C programming with 33 quiz questions across 11 topics, from variables to tree traversal. Use the browser workspace while writing C, or open the Java desktop edition.

## Try it in a browser

Open **index.html** in Chrome. The entire website is in this file.

1. Choose a topic in **Workspace**. Answer all three questions and select **Check answers** to see explanations.
2. Write C in the editor or open a local C file. **Review code** checks common patterns. Use **Download** to keep your draft. Compile and run your program separately with a C compiler.
3. Open **Dashboard** to see scores and **History** to filter by topic. Each question counts as one attempt.
4. Follow **Study plan** to practise prerequisites first. The study target is 70%. A score of 75% earns the Strong label.
5. **Load demo student** replaces your history with 24 example answers. **Progress** compares later results against those starting scores. **Reset progress** clears your scores and keeps the C draft.

The demo starts with 8 correct answers out of 24 (33.3%). For example, recursion starts at 3 out of 4 (75%). A topic with no attempts displays N/A. A topic with attempted questions and zero correct answers displays 0%.

The browser stores scores and drafts locally per site and browser profile. The Java app uses a separate local save file.

## Open the desktop edition

With Java 17 or later, double-click **Start.cmd** on Windows or run the following command from the project folder.

    java -jar CP-Compass.jar

For the full desktop walkthrough, see [DESKTOP.md](DESKTOP.md).

## Code guide

| File | What it does |
| --- | --- |
| index.html | Ready-to-use website with embedded CSS, JavaScript, quizzes and example data |
| web/site.html and web/generate.cjs | Website template and script that imports the question bank and demo titles from Java |
| CompassUI.java | Java desktop screens and navigation |
| Main.java | Student state, saved progress, baseline and console entry point |
| PracticeHistory.java | Topic definitions, demo attempts, filtering and file storage |
| SkillMastery.java | Per-topic and overall accuracy |
| Course.java | Joins the question banks and saves graded attempts |
| CPCompass.java | Algorithm prerequisites and skill gaps |
| LearningPath.java | Suggested study sequence |
| PracticeQuiz.java | Questions, grading, answer explanations and progress comparisons |
| CodeReview.java | C pattern suggestions |
| CompassSession.java and Example.java | Team session logic and console examples |
| tests/ | Chrome tests for the website |

## Build and test

Run commands from the project root. To compile the desktop sources with JDK 17 or later, run these commands in a terminal that expands file wildcards, or use Command Prompt on Windows.

    javac --release 17 -encoding UTF-8 -d build *.java
    java -cp build CompassUI

Run the Java checks individually.

    java -ea -cp build TestCompass
    java -ea -cp build StudentTest
    java -ea -cp build BeginnerTest
    java -ea -cp build CombinedTest
    java -ea -cp build Check
    java -ea -cp build Regression

To update the desktop launcher after rebuilding, package the classes again.

    jar --create --file CP-Compass.jar --main-class CompassUI -C build .

To edit the site, change web/site.html and regenerate index.html using Node.js. Regeneration overwrites direct edits to index.html.

    node web/generate.cjs

For browser testing, install Google Chrome and Node.js, then run these commands.

    npm install --no-save --package-lock=false playwright
    node tests/webtest.cjs
    node tests/audit.cjs
    node tests/final-http.cjs

## Publish

Keep index.html at the top level of the repository. For a website-only deployment, upload that file to Vercel Drop. It runs as a static page with no build command.
