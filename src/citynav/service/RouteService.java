package citynav.service;

import citynav.algorithms.DijkstraShortestPath;
import citynav.graph.CityMap;
import citynav.model.Route;
import edu.princeton.cs.algs4.BreadthFirstDirectedPaths;
import edu.princeton.cs.algs4.DijkstraSP;
import edu.princeton.cs.algs4.DirectedEdge;

import java.util.ArrayList;
import java.util.List;

/**
 * Answers route queries on a CityMap using three algorithms:
 *
 *   DIJKSTRA        - our own Dijkstra (DijkstraShortestPath + IndexMinHeap), shortest by distance
 *   DIJKSTRA_ALGS4  - algs4 DijkstraSP, used to double-check our implementation
 *   BFS             - algs4 BreadthFirstDirectedPaths, fewest road segments (ignores distance)
 */
public class RouteService {

    public enum Algorithm {
        DIJKSTRA("Dijkstra (own)"),
        DIJKSTRA_ALGS4("Dijkstra (algs4)"),
        BFS("BFS (fewest roads)");

        private final String label;

        Algorithm(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private final CityMap map;

    public RouteService(CityMap map) {
        this.map = map;
    }

    /** Shortest route by distance (own Dijkstra). */
    public Route shortestRoute(String from, String to) {
        return findRoute(from, to, Algorithm.DIJKSTRA);
    }

    /** Route with the fewest road segments (BFS). */
    public Route fewestRoadsRoute(String from, String to) {
        return findRoute(from, to, Algorithm.BFS);
    }

    /** Runs the chosen algorithm and converts its result into a Route. */
    public Route findRoute(String from, String to, Algorithm algorithm) {
        int s = map.idOf(from);   // throws IllegalArgumentException for unknown names
        int t = map.idOf(to);

        long start = System.nanoTime();
        List<Integer> vertices;
        switch (algorithm) {
            case DIJKSTRA: {
                DijkstraShortestPath sp = new DijkstraShortestPath(map.graph(), s);
                vertices = sp.hasPathTo(t) ? edgesToVertices(s, sp.pathTo(t)) : null;
                break;
            }
            case DIJKSTRA_ALGS4: {
                DijkstraSP sp = new DijkstraSP(map.graph(), s);
                vertices = sp.hasPathTo(t) ? edgesToVertices(s, sp.pathTo(t)) : null;
                break;
            }
            case BFS: {
                BreadthFirstDirectedPaths bfs = new BreadthFirstDirectedPaths(map.unweightedGraph(), s);
                vertices = null;
                if (bfs.hasPathTo(t)) {
                    vertices = new ArrayList<>();
                    for (int v : bfs.pathTo(t)) vertices.add(v);
                }
                break;
            }
            default:
                throw new IllegalStateException("Unknown algorithm " + algorithm);
        }
        long elapsed = System.nanoTime() - start;

        if (vertices == null) return Route.none(algorithm.label(), elapsed);

        // Build the readable route and sum the real road lengths (BFS does not know them).
        List<String> stops = new ArrayList<>();
        double total = 0.0;
        for (int i = 0; i < vertices.size(); i++) {
            stops.add(map.nameOf(vertices.get(i)));
            if (i > 0) total += map.roadDistance(vertices.get(i - 1), vertices.get(i));
        }
        return new Route(algorithm.label(), stops, total, elapsed);
    }

    /** Runs Dijkstra and BFS on the same pair, for the side-by-side comparison. */
    public Route[] compare(String from, String to) {
        return new Route[] {
                findRoute(from, to, Algorithm.DIJKSTRA),
                findRoute(from, to, Algorithm.BFS)
        };
    }

    /**
     * Compares Dijkstra and BFS on every ordered pair of locations (s != t) that has a route.
     * One Dijkstra and one BFS run per source, so the cost is V * (E log V + V + E).
     */
    public ComparisonSummary compareAllPairs() {
        ComparisonSummary summary = new ComparisonSummary();
        int V = map.locationCount();
        for (int s = 0; s < V; s++) {
            DijkstraShortestPath sp = new DijkstraShortestPath(map.graph(), s);
            BreadthFirstDirectedPaths bfs = new BreadthFirstDirectedPaths(map.unweightedGraph(), s);
            for (int t = 0; t < V; t++) {
                if (t == s || !sp.hasPathTo(t)) continue;
                double bfsDistance = 0.0;
                int prev = -1;
                for (int v : bfs.pathTo(t)) {
                    if (prev != -1) bfsDistance += map.roadDistance(prev, v);
                    prev = v;
                }
                int dijkstraSegments = 0;
                for (DirectedEdge ignored : sp.pathTo(t)) dijkstraSegments++;
                summary.add(map.nameOf(s), map.nameOf(t), sp.distTo(t), bfsDistance,
                        dijkstraSegments, bfs.distTo(t));
            }
        }
        return summary;
    }

    private static List<Integer> edgesToVertices(int source, Iterable<DirectedEdge> path) {
        List<Integer> vertices = new ArrayList<>();
        vertices.add(source);
        for (DirectedEdge e : path) vertices.add(e.to());
        return vertices;
    }
}
