#!/bin/sh
# Linux/macOS use ':' as class-path separator
java -cp "bin:lib/algs4.jar" citynav.app.Main "$@"
