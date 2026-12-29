@echo off
REM Compiles the application and the tests into the "bin" folder.
if not exist bin mkdir bin
dir /s /b src\*.java test\*.java > sources.txt
javac -encoding UTF-8 --release 11 -cp lib\algs4.jar -d bin @sources.txt
set ERR=%ERRORLEVEL%
del sources.txt
if %ERR% neq 0 (echo BUILD FAILED & exit /b %ERR%)
echo Build OK - classes are in bin\
