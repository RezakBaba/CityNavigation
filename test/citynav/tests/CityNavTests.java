package citynav.tests;

import citynav.algorithms.DijkstraShortestPath;
import citynav.algorithms.IndexMinHeap;
import citynav.graph.CityMap;
import citynav.io.MapFileIO;
import citynav.model.Road;
import citynav.model.Route;
import citynav.service.ComparisonSummary;
import citynav.service.RouteService;
import citynav.tools.MapGenerator;
import edu.princeton.cs.algs4.DijkstraSP;
import edu.princeton.cs.algs4.EdgeWeightedDigraph;
import edu.princeton.cs.algs4.StdRandom;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * Test suite for the Smart City Navigation System.
 * Self-contained (no JUnit needed): each test prints PASS/FAIL and a summary is shown at the end.
 *
 * Run:  java -cp "bin;lib/algs4.jar" citynav.tests.CityNavTests
 */
public class CityNavTests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Smart City Navigation - test suite ===\n");

        run("T01 Load dataset: Novagrad has >= 20 locations and >= 35 roads", CityNavTests::testLoadDataset);
        run("T02 Dijkstra finds the shortest route on a small known map", CityNavTests::testDijkstraKnownAnswer);
        run("T03 BFS finds fewer roads but a LONGER route than Dijkstra", CityNavTests::testBfsFewerRoadsButLonger);
        run("T04 Own Dijkstra == algs4 DijkstraSP on random maps (all vertices)", CityNavTests::testOwnDijkstraMatchesAlgs4);
        run("T05 Unknown location name gives a clear error", CityNavTests::testUnknownLocation);
        run("T06 Unreachable destination (disconnected / one-way) -> no route", CityNavTests::testUnreachable);
        run("T07 Start == destination -> route with 0 km and 0 segments", CityNavTests::testSameStartAndDestination);
        run("T08 Removing a road changes the route; adding it back restores it", CityNavTests::testRemoveAndAddRoad);
        run("T09 Invalid roads rejected: duplicate, negative, zero, self-loop", CityNavTests::testInvalidRoads);
        run("T10 One-way vs two-way roads are stored correctly", CityNavTests::testOneWayTwoWay);
        run("T11 Removing a road that does not exist returns false", CityNavTests::testRemoveMissingRoad);
        run("T12 IndexMinHeap (from scratch) returns keys in sorted order + decreaseKey", CityNavTests::testIndexMinHeap);
        run("T13 Empty map / empty heap edge cases", CityNavTests::testEmptyCases);
        run("T14 Generator creates maps of different sizes, fully connected", CityNavTests::testGeneratorSizes);
        run("T15 Save + load gives the same map", CityNavTests::testSaveAndLoad);
        run("T16 Location names are case-insensitive; duplicates rejected", CityNavTests::testNames);
        run("T17 Novagrad: Central Square -> Airport (Dijkstra vs BFS example)", CityNavTests::testNovagradExample);
        run("T18 Timing: route queries on maps of increasing size", CityNavTests::testTimingDifferentSizes);

        System.out.println("\n==========================================");
        System.out.printf("RESULT: %d passed, %d failed, %d total%n", passed, failed, passed + failed);
        System.out.println("==========================================");
        if (failed > 0) System.exit(1);
    }

    // ===================================================================== tests

    private static void testLoadDataset() throws Exception {
        CityMap map = MapFileIO.load("data/novagrad.txt");
        check(map.locationCount() >= 20, "expected >= 20 locations, got " + map.locationCount());
        check(map.roadCount() >= 35, "expected >= 35 roads, got " + map.roadCount());
        check(map.graph().V() == map.locationCount(), "graph V must equal location count");
        check(map.graph().E() == map.roadCount(), "graph E must equal road count");
        info(map.locationCount() + " locations, " + map.roadCount() + " directed roads");
    }

    /**
     * A --1--> B --1--> C --1--> D
     * A --------5-------------> D
     * A --1.5--> C
     * shortest A->D = A,C,D = 2.5
     */
    private static void testDijkstraKnownAnswer() {
        CityMap map = smallMap();
        Route r = new RouteService(map).shortestRoute("A", "D");
        check(r.exists(), "route must exist");
        checkClose(2.5, r.getTotalDistanceKm(), "distance");
        check(r.getStops().equals(Arrays.asList("A", "C", "D")), "path should be A,C,D but was " + r.getStops());
        info(r.toString());
    }

    private static void testBfsFewerRoadsButLonger() {
        CityMap map = smallMap();
        RouteService rs = new RouteService(map);
        Route dijkstra = rs.shortestRoute("A", "D");
        Route bfs = rs.fewestRoadsRoute("A", "D");
        check(bfs.getSegments() == 1, "BFS should use the single direct road, got " + bfs.getSegments());
        checkClose(5.0, bfs.getTotalDistanceKm(), "BFS distance");
        check(bfs.getSegments() < dijkstra.getSegments(), "BFS must use fewer roads");
        check(bfs.getTotalDistanceKm() > dijkstra.getTotalDistanceKm(), "BFS route must be longer in km");
        info(dijkstra + "  vs  " + bfs);
    }

    private static void testOwnDijkstraMatchesAlgs4() {
        int checkedPairs = 0;
        for (int size : new int[] {50, 500, 3000}) {
            CityMap map = MapGenerator.generate(size, size * 4, size);
            EdgeWeightedDigraph g = map.graph();
            StdRandom.setSeed(size);
            for (int k = 0; k < 5; k++) {
                int s = StdRandom.uniformInt(size);
                DijkstraShortestPath own = new DijkstraShortestPath(g, s);
                DijkstraSP lib = new DijkstraSP(g, s);
                for (int v = 0; v < size; v++) {
                    check(own.hasPathTo(v) == lib.hasPathTo(v), "reachability differs at " + v);
                    if (lib.hasPathTo(v)) checkClose(lib.distTo(v), own.distTo(v), "distTo(" + v + ")");
                    checkedPairs++;
                }
            }
        }
        info(checkedPairs + " (source, vertex) distances identical");
    }

    private static void testUnknownLocation() {
        RouteService rs = new RouteService(smallMap());
        expectException(() -> rs.shortestRoute("A", "Atlantis"), "Unknown location");
        expectException(() -> rs.fewestRoadsRoute("Nowhere", "A"), "Unknown location");
        expectException(() -> rs.shortestRoute(null, "A"), "Unknown location");
    }

    private static void testUnreachable() {
        CityMap map = smallMap();
        map.addLocation("Island");                // no roads at all
        RouteService rs = new RouteService(map);
        Route r1 = rs.shortestRoute("A", "Island");
        Route r2 = rs.fewestRoadsRoute("A", "Island");
        check(!r1.exists() && !r2.exists(), "isolated location must be unreachable");
        // all roads in smallMap go "forward", so D -> A is impossible (one-way streets)
        check(!rs.shortestRoute("D", "A").exists(), "D -> A must be unreachable (one-way roads)");
        check(Double.isInfinite(r1.getTotalDistanceKm()), "distance of missing route must be infinite");
    }

    private static void testSameStartAndDestination() {
        Route r = new RouteService(smallMap()).shortestRoute("B", "B");
        check(r.exists(), "route to itself exists");
        checkClose(0.0, r.getTotalDistanceKm(), "distance");
        check(r.getSegments() == 0, "segments must be 0");
    }

    private static void testRemoveAndAddRoad() {
        CityMap map = smallMap();
        RouteService rs = new RouteService(map);
        checkClose(2.5, rs.shortestRoute("A", "D").getTotalDistanceKm(), "before removal");
        check(map.removeRoad("A", "C"), "road A->C should be removed");
        Route after = rs.shortestRoute("A", "D");
        checkClose(3.0, after.getTotalDistanceKm(), "after removal (A,B,C,D = 3)");
        check(after.getStops().equals(Arrays.asList("A", "B", "C", "D")), "new path A,B,C,D, was " + after.getStops());
        check(map.removeRoad("B", "C"), "road B->C should be removed");
        Route after2 = rs.shortestRoute("A", "D");
        checkClose(5.0, after2.getTotalDistanceKm(), "only the direct road is left");
        map.addRoad("A", "C", 1.5);
        checkClose(2.5, rs.shortestRoute("A", "D").getTotalDistanceKm(), "after adding A->C back");
    }

    private static void testInvalidRoads() {
        CityMap map = smallMap();
        expectException(() -> map.addRoad("A", "B", 4.0), "already exists");
        expectException(() -> map.addRoad("B", "D", -1.0), "positive");
        expectException(() -> map.addRoad("B", "D", 0.0), "positive");
        expectException(() -> map.addRoad("B", "D", Double.NaN), "positive");
        expectException(() -> map.addRoad("A", "A", 1.0), "different");
        expectException(() -> map.addTwoWayRoad("A", "B", 1.0), "already exists");
        check(map.roadCount() == 5, "failed additions must not change the map");
    }

    private static void testOneWayTwoWay() {
        CityMap map = new CityMap();
        map.addLocation("X");
        map.addLocation("Y");
        map.addLocation("Z");
        map.addTwoWayRoad("X", "Y", 1.5);
        map.addRoad("Y", "Z", 2.0);
        check(map.roadCount() == 3, "two-way = 2 roads, one-way = 1 road");
        check(map.hasRoad("X", "Y") && map.hasRoad("Y", "X"), "two-way road in both directions");
        check(map.hasRoad("Y", "Z") && !map.hasRoad("Z", "Y"), "one-way road only one direction");
        List<Road> fromY = map.roadsFrom("Y");
        check(fromY.size() == 2, "Y has 2 outgoing roads, got " + fromY.size());
        check(map.removeTwoWayRoad("X", "Y") == 2, "removing a two-way road removes 2 directed roads");
    }

    private static void testRemoveMissingRoad() {
        CityMap map = smallMap();
        check(!map.removeRoad("D", "A"), "D->A does not exist");
        check(map.removeTwoWayRoad("B", "D") == 0, "B<->D does not exist");
        check(map.roadCount() == 5, "nothing removed");
    }

    private static void testIndexMinHeap() {
        IndexMinHeap pq = new IndexMinHeap(10);
        double[] keys = {5.0, 3.0, 8.0, 1.0, 9.0, 2.0, 7.0};
        for (int i = 0; i < keys.length; i++) pq.insert(i, keys[i]);
        pq.decreaseKey(4, 0.5);             // 9.0 -> 0.5 : index 4 must now come first
        check(pq.delMin() == 4, "index 4 should be the minimum after decreaseKey");
        double last = Double.NEGATIVE_INFINITY;
        int count = 1;
        while (!pq.isEmpty()) {
            double k = pq.minKey();
            pq.delMin();
            check(k >= last, "keys must come out in non-decreasing order");
            last = k;
            count++;
        }
        check(count == keys.length, "all elements removed");
        expectException(() -> pq.insert(10, 1.0), "out of range");
    }

    private static void testEmptyCases() {
        CityMap empty = new CityMap();
        check(empty.locationCount() == 0 && empty.roadCount() == 0, "empty map");
        check(empty.graph().V() == 0, "empty graph");
        expectException(() -> new RouteService(empty).shortestRoute("A", "B"), "Unknown location");
        expectException(() -> empty.addLocation("   "), "empty");
        IndexMinHeap pq = new IndexMinHeap(3);
        check(pq.isEmpty(), "new heap is empty");
        try {
            pq.delMin();
            fail("delMin on empty heap must throw");
        } catch (java.util.NoSuchElementException expected) {
            // ok
        }
    }

    private static void testGeneratorSizes() {
        for (int V : new int[] {20, 100, 1000, 10000}) {
            int E = 4 * V;
            CityMap map = MapGenerator.generate(V, E, 1L);
            check(map.locationCount() == V, "V should be " + V);
            check(map.roadCount() == E, "E should be " + E + " but is " + map.roadCount());
            DijkstraShortestPath sp = new DijkstraShortestPath(map.graph(), 0);
            for (int v = 0; v < V; v++) check(sp.hasPathTo(v), "generated map must be connected");
            info("V=" + V + " E=" + E + " connected");
        }
        expectException(() -> MapGenerator.generate(10, 5, 1L), "at least");
    }

    private static void testSaveAndLoad() throws Exception {
        CityMap original = MapFileIO.load("data/novagrad.txt");
        File tmp = File.createTempFile("citynav", ".txt");
        tmp.deleteOnExit();
        MapFileIO.save(original, tmp.getPath());
        CityMap copy = MapFileIO.load(tmp.getPath());
        check(copy.locationCount() == original.locationCount(), "same number of locations");
        check(copy.roadCount() == original.roadCount(), "same number of roads");
        Route a = new RouteService(original).shortestRoute("Airport", "Lake Resort");
        Route b = new RouteService(copy).shortestRoute("Airport", "Lake Resort");
        checkClose(a.getTotalDistanceKm(), b.getTotalDistanceKm(), "same shortest distance");
    }

    private static void testNames() {
        CityMap map = new CityMap();
        check(map.addLocation("Central Square"), "first add succeeds");
        check(!map.addLocation("central square"), "duplicate (different case) rejected");
        check(map.hasLocation("CENTRAL SQUARE"), "lookup is case-insensitive");
        check(map.nameOf(map.idOf("central square")).equals("Central Square"), "original spelling kept");
        expectException(() -> map.addLocation("Bad,Name"), "comma");
        expectException(() -> map.addLocation("123"), "number");
    }

    private static void testNovagradExample() throws Exception {
        CityMap map = MapFileIO.load("data/novagrad.txt");
        RouteService rs = new RouteService(map);
        Route[] r = rs.compare("Central Square", "Airport");
        info(r[0].toString());
        info(r[1].toString());
        check(r[1].getSegments() == 1, "BFS takes the direct highway (1 road)");
        check(r[0].getTotalDistanceKm() < r[1].getTotalDistanceKm(), "Dijkstra route is shorter in km");
        ComparisonSummary s = rs.compareAllPairs();
        check(s.getPairs() == map.locationCount() * (map.locationCount() - 1), "all pairs reachable in Novagrad");
        info(String.format("all pairs: BFS longer in %d of %d trips (%.1f%%)",
                s.getBfsLonger(), s.getPairs(), s.getBfsLongerPercent()));
    }

    private static void testTimingDifferentSizes() {
        for (int V : new int[] {100, 1000, 10000, 50000}) {
            CityMap map = MapGenerator.generate(V, 4 * V, 3L);
            RouteService rs = new RouteService(map);
            map.graph();   // build graph first so it is not part of the timing
            Route d = rs.findRoute("L0", "L" + (V - 1), RouteService.Algorithm.DIJKSTRA);
            Route b = rs.findRoute("L0", "L" + (V - 1), RouteService.Algorithm.BFS);
            check(d.exists() && b.exists(), "route exists");
            check(d.getTotalDistanceKm() <= b.getTotalDistanceKm() + 1e-9, "Dijkstra never longer than BFS");
            info(String.format("V=%6d  Dijkstra %.3f ms (%.2f km, %d roads)   BFS %.3f ms (%.2f km, %d roads)",
                    V, d.getComputeTimeNanos() / 1e6, d.getTotalDistanceKm(), d.getSegments(),
                    b.getComputeTimeNanos() / 1e6, b.getTotalDistanceKm(), b.getSegments()));
        }
    }

    // ===================================================================== helpers

    /** Small one-way test map: A->B 1, B->C 1, C->D 1, A->D 5, A->C 1.5. */
    private static CityMap smallMap() {
        CityMap map = new CityMap();
        for (String s : new String[] {"A", "B", "C", "D"}) map.addLocation(s);
        map.addRoad("A", "B", 1.0);
        map.addRoad("B", "C", 1.0);
        map.addRoad("C", "D", 1.0);
        map.addRoad("A", "D", 5.0);
        map.addRoad("A", "C", 1.5);
        return map;
    }

    interface TestBody {
        void run() throws Exception;
    }

    private static void run(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (AssertionError | Exception e) {
            failed++;
            System.out.println("[FAIL] " + name + "\n       -> " + e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkClose(double expected, double actual, String what) {
        if (Math.abs(expected - actual) > 1e-9) {
            throw new AssertionError(what + ": expected " + expected + " but got " + actual);
        }
    }

    private static void fail(String message) {
        throw new AssertionError(message);
    }

    private static void expectException(Runnable r, String messagePart) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().toLowerCase().contains(messagePart.toLowerCase())) {
                throw new AssertionError("exception message \"" + e.getMessage() + "\" does not contain \"" + messagePart + "\"");
            }
            return;
        }
        throw new AssertionError("expected an IllegalArgumentException containing \"" + messagePart + "\"");
    }

    private static void info(String s) {
        System.out.println("       " + s);
    }
}
