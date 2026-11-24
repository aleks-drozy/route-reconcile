#!/bin/sh
# The repo root is passed to Main, so a file given on the command line is found from the current folder.
# The first run compiles the main sources once with the JDK's own compiler (no Maven, no network) into
# target/demo-classes. Later runs start from the compiled classes and compile again when a source file is new,
# removed or newer than the start of the last compile.
root="$(dirname "$0")"
src="$root/src/main/java"
out="$root/target/demo-classes"
list="$(cd "$src" && find . -name '*.java' | sort)"
if [ ! -f "$out/.compiled" ] || [ "$list" != "$(cat "$out/.compiled")" ] \
    || [ -n "$(find "$src" -name '*.java' -newer "$out/.compiled")" ]; then
    java "$root/tools/JavaCheck.java" || exit 3
    rm -rf "$out"
    mkdir -p "$root/target"
    printf '%s\n' "$list" > "$root/target/demo-compiling"
    java -m jdk.compiler/com.sun.tools.javac.Main --release 21 -encoding UTF-8 -d "$out" -sourcepath "$src" \
        "$src/routes/Main.java" || exit 3
    mv "$root/target/demo-compiling" "$out/.compiled" || exit 3
fi
java "-Droutes.root=$root" -cp "$out" routes.Main "$@"
