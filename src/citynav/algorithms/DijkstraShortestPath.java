package citynav.algorithms;

import edu.princeton.cs.algs4.DirectedEdge;
import edu.princeton.cs.algs4.EdgeWeightedDigraph;
import edu.princeton.cs.algs4.Stack;

/**
 * WRITTEN FROM SCRATCH (core algorithm of the project).
 *
 * Dijkstra's single-source shortest-path algorithm on an algs4 EdgeWeightedDigraph,
 * using our own IndexMinHeap (binary heap) as the priority queue.
 *
 * Idea:
 *   1. distTo[source] = 0, every other distance = infinity.
 *   2. Repeatedly take the closest location v that is not finished yet (delMin).
 *   3. "Relax" every road v -> w: if going through v gives a shorter distance to w,
 *      update distTo[w], remember the road in edgeTo[w] and update w in the heap.
 *   Because all road lengths are non-negative, a location's distance is final
 *   once it is removed from the heap.
 *
 * Time:  O(E log V)  - each road is relaxed once, each heap operation costs O(log V)
 * Space: O(V)        - distTo, edgeTo and the heap
 */
public class DijkstraShortestPath {

    private final double[] distTo;       // distTo[v] = length of shortest known path source -> v
    private final DirectedEdge[] edgeTo; // edgeTo[v] = last road on that shortest path
    private final int source;

    public DijkstraShortestPath(EdgeWeightedDigraph g, int source) {
        int V = g.V();
        if (source < 0 || source >= V) {
            throw new IllegalArgumentException("source " + source + " is not a valid vertex");
        }
        for (DirectedEdge e : g.edges()) {
            if (e.weight() < 0) {
                throw new IllegalArgumentException("Dijkstra requires non-negative weights; found " + e);
            }
        }

        this.source = source;
        distTo = new double[V];
        edgeTo = new DirectedEdge[V];
        for (int v = 0; v < V; v++) distTo[v] = Double.POSITIVE_INFINITY;
        distTo[source] = 0.0;

        IndexMinHeap pq = new IndexMinHeap(V);
        pq.insert(source, 0.0);
        while (!pq.isEmpty()) {
            int v = pq.delMin();                 // closest unfinished location
            for (DirectedEdge e : g.adj(v)) {
                relax(e, pq);
            }
        }
    }

    private void relax(DirectedEdge e, IndexMinHeap pq) {
        int v = e.from();
        int w = e.to();
        double newDist = distTo[v] + e.weight();
        if (newDist < distTo[w]) {
            distTo[w] = newDist;
            edgeTo[w] = e;
            if (pq.contains(w)) pq.decreaseKey(w, newDist);
            else                pq.insert(w, newDist);
        }
    }

    public int source() {
        return source;
    }

    public double distTo(int v) {
        validate(v);
        return distTo[v];
    }

    public boolean hasPathTo(int v) {
        validate(v);
        return distTo[v] < Double.POSITIVE_INFINITY;
    }

    /** The roads on the shortest path source -> v, in travel order; null if unreachable. */
    public Iterable<DirectedEdge> pathTo(int v) {
        validate(v);
        if (!hasPathTo(v)) return null;
        Stack<DirectedEdge> path = new Stack<>();          // algs4 Stack reverses the order for us
        for (DirectedEdge e = edgeTo[v]; e != null; e = edgeTo[e.from()]) {
            path.push(e);
        }
        return path;
    }

    private void validate(int v) {
        if (v < 0 || v >= distTo.length) {
            throw new IllegalArgumentException("vertex " + v + " out of range");
        }
    }
}
