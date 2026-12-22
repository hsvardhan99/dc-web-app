#!/bin/bash
# Runs the tests on a Mac without Eclipse or Maven.
#
#   bash run-test.sh                      runs every module in testng.xml, in app-flow order
#   bash run-test.sh "07 Chats"           runs one module (a <test name> in testng.xml)
#   bash run-test.sh Test_003_Speakers    runs one test class
#   bash run-test.sh list                 lists the modules and test classes
#
#   HEADLESS=true bash run-test.sh        runs without opening browser windows
#
# Reports are written to test-output/ (open test-output/index.html).

cd "$(dirname "$0")" || exit 1

TEST="$1"
LIBS="$HOME/.m2/repository"     # libraries already downloaded by Eclipse / VS Code
OUT="$(mktemp -d)"

list_all() {
    echo "Modules (bash run-test.sh \"<module>\"):"
    grep -o '<test name="[^"]*"' testng.xml | sed 's/<test name="/   /; s/"$//'
    echo "Test classes (bash run-test.sh <class>):"
    find src/test/java/com/Test -name 'Test_*.java' | sed 's#.*/##; s/.java$//' | sort | sed 's/^/   /'
}

MODE=""; CLASS=""
if [ "$TEST" = "list" ]; then
    list_all; exit 0
elif [ -n "$TEST" ] && grep -q "<test name=\"$TEST\"" testng.xml; then
    MODE="module"
elif [ -n "$TEST" ]; then
    FILE="$(find src/test/java/com/Test -name "$TEST.java" | head -1)"
    if [ -z "$FILE" ]; then
        echo "Not found: '$TEST'."; list_all; exit 1
    fi
    MODE="class"
    CLASS="$(echo "${FILE#src/test/java/}" | sed 's/.java$//; s#/#.#g')"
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

if [ -z "$MODE" ]; then
    # Whole suite (the listener is already set in testng.xml)
    "$JAVA" $JVM_FLAGS -cp "$OUT:$JARS" org.testng.TestNG -d test-output testng.xml
elif [ "$MODE" = "module" ]; then
    "$JAVA" $JVM_FLAGS -cp "$OUT:$JARS" org.testng.TestNG -d test-output -testnames "$TEST" testng.xml
else
    "$JAVA" $JVM_FLAGS -cp "$OUT:$JARS" org.testng.TestNG -d test-output \
        -listener com.Listeners.TestListener -testclass "$CLASS"
fi
