#!/bin/sh
# Compiles the application and the tests into "bin" (Linux / macOS / Git Bash)
mkdir -p bin
javac -encoding UTF-8 --release 11 -cp lib/algs4.jar -d bin $(find src test -name "*.java") && echo "Build OK - classes are in bin/"
