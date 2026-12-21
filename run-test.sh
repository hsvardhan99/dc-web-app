#!/bin/bash
# Runs the tests on a Mac without Eclipse or Maven.
#
#   bash run-test.sh                      runs every test in testng.xml
#   bash run-test.sh Test_003_Speakers    runs one test class
#
#   HEADLESS=true bash run-test.sh        runs without opening browser windows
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

# The project needs Java 25. Use JAVA_HOME if it is 25, otherwise look for it.
is_java25() { [ -x "$1/bin/java" ] && "$1/bin/java" -version 2>&1 | grep -q 'version "25'; }

find_java25() {
    # java_home falls back to another version when 25 is missing, so check it
    for dir in "$JAVA_HOME" "$(/usr/libexec/java_home -v 25 2>/dev/null)" \
               "$HOME"/.jdk/jdk-25*/jdk-25*/Contents/Home \
               "$HOME"/Library/Java/JavaVirtualMachines/*25*/Contents/Home \
               /Library/Java/JavaVirtualMachines/*25*/Contents/Home; do
        if [ -n "$dir" ] && is_java25 "$dir"; then
            echo "$dir"; return
        fi
    done
}
JAVA25="$(find_java25)"
if [ -z "$JAVA25" ]; then
    echo "Java 25 was not found. Install JDK 25 or set JAVA_HOME to it."
    exit 1
fi
JAVAC="$JAVA25/bin/javac"
JAVA="$JAVA25/bin/java"

# HEADLESS=true is passed to the tests (see isHeadless() in Base.java)
JVM_FLAGS=""
[ -n "$HEADLESS" ] && JVM_FLAGS="-Dheadless=$HEADLESS"

# Use the same Selenium and TestNG versions as pom.xml
JARS=$(find "$LIBS" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' |
    grep -v -e /xgenplus -e /seleniumhq/selenium/ -e /org/testng/testng/ | tr '\n' ':')
JARS="$JARS$(find "$LIBS/org/seleniumhq/selenium" -name '*-4.35.0.jar' | tr '\n' ':')"
JARS="$JARS$LIBS/org/testng/testng/7.11.0/testng-7.11.0.jar"

"$JAVAC" --release 25 -cp "$JARS" -d "$OUT" $(find src/test/java -name '*.java') || exit 1

if [ -z "$TEST" ]; then
    # Whole suite (the listener is already set in testng.xml)
    "$JAVA" $JVM_FLAGS -cp "$OUT:$JARS" org.testng.TestNG -d test-output testng.xml
else
    "$JAVA" $JVM_FLAGS -cp "$OUT:$JARS" org.testng.TestNG -d test-output \
        -listener com.Listeners.TestListener -testclass "com.Test.$TEST"
fi
