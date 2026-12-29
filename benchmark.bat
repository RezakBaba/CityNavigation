@echo off
REM Runs the full Dijkstra vs BFS benchmark and writes results\benchmark_results.csv
java -Xmx2g -cp "bin;lib\algs4.jar" citynav.tools.Benchmark results\benchmark_results.csv
