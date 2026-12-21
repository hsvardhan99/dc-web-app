#!/bin/bash
# Runs the tests on a Mac without Eclipse or Maven.
#
#   bash run-test.sh                      runs every test in testng.xml
#   bash run-test.sh Test_003_Speakers    runs one test class
#
# Reports are written to test-output/ (open test-output/index.html).

cd "$(dirname "$0")" || exit 1

TEST="$1"
LIBS="$HOME/.m2/repository"     # libraries already downloaded by Eclipse / VS Code
OUT="$(mktemp -d)"

if [ -n "$TEST" ] && [ ! -f "src/test/java/com/Test/$TEST.java" ]; then
    echo "Test not found: '$TEST'. Available tests:"
    ls src/test/java/com/Test | sed 's/.java//'
    exit 1
fi

# Use the same Selenium and TestNG versions as pom.xml
JARS=$(find "$LIBS" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' |
    grep -v -e /xgenplus -e /seleniumhq/selenium/ -e /org/testng/testng/ | tr '\n' ':')
JARS="$JARS$(find "$LIBS/org/seleniumhq/selenium" -name '*-4.35.0.jar' | tr '\n' ':')"
JARS="$JARS$LIBS/org/testng/testng/7.11.0/testng-7.11.0.jar"

javac --release 25 -cp "$JARS" -d "$OUT" $(find src/test/java -name '*.java') || exit 1

if [ -z "$TEST" ]; then
    # Whole suite (the listener is already set in testng.xml)
    java -cp "$OUT:$JARS" org.testng.TestNG -d test-output testng.xml
else
    java -cp "$OUT:$JARS" org.testng.TestNG -d test-output \
        -listener com.Listeners.TestListener -testclass "com.Test.$TEST"
fi
