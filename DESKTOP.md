# CP Compass | C practice
Extract the ZIP first. On Windows double-click Start.cmd. With Java 17 or newer you can also run java -jar CP-Compass.jar.

1. Start with Variables on the dashboard or load the sample student. Loading the demo replaces the current history.
2. Choose Practice, answer three questions and click Check my answers. Read the explanations.
3. Check History for individual results and Dashboard for your overall scores. Unassessed means you have not tried the topic yet.
4. Study plan suggests up to three steps and shows the algorithm prerequisite map and gaps. The study target is 70%. The Strong badge starts at 75%.
5. Progress compares whole percentage points against the six demo starting scores. The five additional topics have no starting score.
6. Paste C code into C code tips for pattern suggestions. The tool does not run the code.

Your answers are saved in cp_compass.save in the launch folder. Use one window at a time. Reset clears saved data.

## Team code
CompassUI is the desktop entry point. Main manages saving, PracticeHistory records attempts and SkillMastery computes cumulative accuracy. Course combines the topic lists and adds 15 algorithm questions to the 18 fundamentals questions. CPCompass handles the algorithm map and gaps. LearningPath, PracticeQuiz and CodeReview provide recommendations, grading, comparison and tips. CompassSession and the original console examples are included for reference. Use CompassUI for all features.

Local integration of shreya 7346682, saumya f3804de and shivang b96fdd8.
Build with javac --release 17 -encoding UTF-8 -d build *.java
Launch with java -cp build CompassUI
Run java -ea -cp build CombinedTest and repeat with TestCompass, StudentTest, Check, Regression and BeginnerTest.
