@echo off
REM Starts the menu application. Optional argument: map file (default data\novagrad.txt)
java -cp "bin;lib\algs4.jar" citynav.app.Main %*
