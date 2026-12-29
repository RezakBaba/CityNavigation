@echo off
REM Generates a random city map.  Usage: generate.bat V E outputFile [seed]
java -cp "bin;lib\algs4.jar" citynav.tools.MapGenerator %*
