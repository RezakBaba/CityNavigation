# Smart City Navigation System

**Data Structures Term Project 2026/2027, Project 1**
Java + Princeton *Algorithms, 4th Edition* library (algs4)

**Student:** Rezak Sadiku, Computer Engineering

**Git repository:** this folder is a Git repository. The full commit history is in the `.git` folder included in the ZIP (view it with `git log`).

The program stores a city as a weighted directed graph (locations are vertices, roads are edges with a length in km).
It finds the shortest route between two locations with **Dijkstra's algorithm** and compares it with **BFS**, which finds the route with the fewest roads.

---

## 1. Requirements

* **Java JDK 11 or newer** (tested with OpenJDK 21). Check with `java -version` and `javac -version`.
* The algs4 library is already included as `lib/algs4.jar`, so nothing else needs to be downloaded.

## 2. Build and run (Windows)

Open a terminal **in this folder** and run the commands below. In PowerShell, put `.\` in front of each one, for example `.\build.bat`.

```bat
build.bat          REM compile everything into bin\
run.bat            REM start the menu application (loads data\novagrad.txt)
test.bat           REM run the 18 automated tests
benchmark.bat      REM full Dijkstra vs BFS benchmark (takes about 1 minute)
```

Load a different map: `run.bat data\generated_1000.txt`

## 3. Build and run (Linux / macOS / Git Bash)

```sh
sh build.sh
sh run.sh
sh test.sh
```

## 4. Manual commands (any OS)

On Linux or macOS, replace `;` with `:` in the class path.

```sh
javac -encoding UTF-8 -cp lib/algs4.jar -d bin src/citynav/*/*.java test/citynav/tests/*.java
java  -cp "bin;lib/algs4.jar" citynav.app.Main [mapFile]
java  -cp "bin;lib/algs4.jar" citynav.tests.CityNavTests
java  -cp "bin;lib/algs4.jar" citynav.tools.Benchmark results/benchmark_results.csv
java  -cp "bin;lib/algs4.jar" citynav.tools.MapGenerator 1000 4000 data/my_city.txt 42
java  -cp "bin;lib/algs4.jar" citynav.tools.ReportFigures
```

**IntelliJ IDEA:** open the folder, mark `src` and `test` as source roots, then go to *File → Project Structure → Libraries → + → Java* and add `lib/algs4.jar`.
Run `citynav.app.Main` with the working directory set to the project folder.

## 5. Using the application

```
 1. List all locations
 2. Shortest route (Dijkstra)
 3. Route with fewest roads (BFS)
 4. Compare Dijkstra vs BFS for one trip
 5. Compare Dijkstra vs BFS for ALL trips (summary)
 6. Show roads leaving a location
 7. Add a road
 8. Remove a road
 9. Add a location
10. Load map from file
11. Save map to file
12. Quick performance benchmark
 0. Exit
```

You can enter a location by its **name** (case does not matter) or by its **number** from option 1.
Try option 4 with `Central Square` → `Airport`: BFS takes the direct 18 km highway (1 road), while Dijkstra finds a 12 km route over 3 roads.

## 6. Project structure

```
CityNavigation/
├── src/citynav/
│   ├── app/Main.java                       menu-driven console UI
│   ├── model/Road.java, Route.java         value objects
│   ├── graph/CityMap.java                  the city graph (HashST + EdgeWeightedDigraph), add/remove roads
│   ├── algorithms/DijkstraShortestPath.java  ★ written from scratch
│   ├── algorithms/IndexMinHeap.java          ★ written from scratch (binary-heap priority queue)
│   ├── service/RouteService.java           runs Dijkstra / BFS and builds Route objects
│   ├── service/ComparisonSummary.java      statistics of the Dijkstra-vs-BFS comparison
│   ├── io/MapFileIO.java                   load/save map files
│   └── tools/MapGenerator.java             dataset generator (random city maps)
│       tools/Benchmark.java                performance measurements
│       tools/ReportFigures.java            draws the chart and UML diagram for the report
├── test/citynav/tests/CityNavTests.java    18 automated tests (no JUnit needed)
├── test/demo_input.txt                     scripted demo session
├── data/novagrad.txt                       main dataset: 25 locations, 95 directed roads
├── data/generated_*.txt                    generated maps (100, 1,000, 10,000 locations)
├── results/                                test output, benchmark output, sample session
├── docs/Technical_Report.pdf               technical report (source: docs/report_source.html)
├── docs/figures/                           UML diagram and benchmark chart
└── lib/algs4.jar                           Princeton algs4 library
```

## 7. Datasets

| File | Locations | Directed roads | Source |
|---|---|---|---|
| `data/novagrad.txt` | 25 | 95 (46 two-way + 3 one-way streets) | hand-made fictional city |
| `data/generated_100.txt` | 100 | 400 | `MapGenerator 100 400 … 42` |
| `data/generated_1000.txt` | 1,000 | 4,000 | `MapGenerator 1000 4000 … 42` |
| `data/generated_10000.txt` | 10,000 | 40,000 | `MapGenerator 10000 40000 … 42` |

File format, one road per line: `From,To,DistanceKm,TWO|ONE` (TWO = two-way street).
Lines that start with `#` are comments, and `LOCATION,Name` adds a location that has no roads.

## 8. Tests

Run `test.bat` (or `sh test.sh`). The suite contains 18 tests covering:
normal routes, the BFS-vs-Dijkstra difference, our Dijkstra against algs4 `DijkstraSP` on random maps,
unknown names, unreachable locations, start = destination, adding and removing roads, invalid input,
the heap, an empty map, generated maps of different sizes, save/load, and timings.
Expected output: `RESULT: 18 passed, 0 failed` (see `results/test_output.txt`).

To replay the demo session:
`java -Dcitynav.echo=true -cp "bin;lib/algs4.jar" citynav.app.Main < test/demo_input.txt`

## 9. Library code vs. own code

| Written from scratch | Used from algs4 |
|---|---|
| `DijkstraShortestPath` (Dijkstra's algorithm) | `EdgeWeightedDigraph`, `DirectedEdge`, `Digraph` |
| `IndexMinHeap` (indexed binary-heap priority queue) | `BreadthFirstDirectedPaths` (BFS) |
| `CityMap` (road table + lazy graph rebuild for road removal) | `DijkstraSP` (only to verify our Dijkstra and in the benchmark) |
| `MapGenerator`, `Benchmark`, UI, tests | `SeparateChainingHashST` (the book's hash symbol table), `Stack`, `StdRandom` |
