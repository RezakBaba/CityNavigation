package citynav.graph;

import citynav.model.Road;
import edu.princeton.cs.algs4.Digraph;
import edu.princeton.cs.algs4.DirectedEdge;
import edu.princeton.cs.algs4.EdgeWeightedDigraph;
import edu.princeton.cs.algs4.SeparateChainingHashST;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The city map: locations are vertices, roads are weighted directed edges.
 *
 * Design (how road removal is handled):
 *   algs4's EdgeWeightedDigraph has no removeEdge() method, so the "source of truth"
 *   is a hash symbol table of roads keyed by "fromId->toId". Adding or removing a road
 *   only changes that table and marks the graph as "dirty". The EdgeWeightedDigraph is
 *   rebuilt (O(V + E)) the next time an algorithm asks for it. Many edits in a row
 *   therefore cost a single rebuild.
 *
 * Name lookup:
 *   - nameToId : SeparateChainingHashST  (algs4 hash ST)  name -> vertex index, O(1) average
 *   - idToName : ArrayList               vertex index -> name, O(1)
 *   Names are matched case-insensitively ("central square" == "Central Square").
 */
public class CityMap {

    private final SeparateChainingHashST<String, Integer> nameToId = new SeparateChainingHashST<>();
    private final List<String> idToName = new ArrayList<>();
    private final SeparateChainingHashST<String, Road> roads = new SeparateChainingHashST<>();

    private EdgeWeightedDigraph graph;   // cached weighted graph; rebuilt when dirty
    private Digraph unweighted;          // cached unweighted copy for BFS
    private boolean dirty = true;

    // ------------------------------------------------------------------ locations

    /**
     * Adds a new location.
     * @return true if it was added, false if a location with that name already exists
     */
    public boolean addLocation(String name) {
        String clean = validateName(name);
        String key = normalize(clean);
        if (nameToId.contains(key)) return false;
        nameToId.put(key, idToName.size());
        idToName.add(clean);
        dirty = true;
        return true;
    }

    public boolean hasLocation(String name) {
        return name != null && nameToId.contains(normalize(name));
    }

    /** Vertex index of a location; throws if the name is unknown. */
    public int idOf(String name) {
        if (name == null || !nameToId.contains(normalize(name))) {
            throw new IllegalArgumentException("Unknown location: \"" + name + "\"");
        }
        return nameToId.get(normalize(name));
    }

    /** Display name of a vertex index. */
    public String nameOf(int id) {
        if (id < 0 || id >= idToName.size()) {
            throw new IllegalArgumentException("Invalid location index: " + id);
        }
        return idToName.get(id);
    }

    /** Number of locations (vertices). */
    public int locationCount() {
        return idToName.size();
    }

    /** All location names in index order. */
    public List<String> locations() {
        return Collections.unmodifiableList(idToName);
    }

    // ------------------------------------------------------------------ roads

    /** Adds a one-way road from -> to. Throws IllegalArgumentException on invalid input. */
    public void addRoad(String from, String to, double distanceKm) {
        int v = idOf(from);
        int w = idOf(to);
        if (v == w) {
            throw new IllegalArgumentException("A road must connect two different locations.");
        }
        if (Double.isNaN(distanceKm) || Double.isInfinite(distanceKm) || distanceKm <= 0) {
            throw new IllegalArgumentException("Distance must be a positive number, got: " + distanceKm);
        }
        String key = roadKey(v, w);
        if (roads.contains(key)) {
            throw new IllegalArgumentException("Road already exists: " + roads.get(key));
        }
        roads.put(key, new Road(nameOf(v), nameOf(w), distanceKm));
        dirty = true;
    }

    /** Adds a two-way street, stored as two directed roads. */
    public void addTwoWayRoad(String a, String b, double distanceKm) {
        int v = idOf(a);
        int w = idOf(b);
        // check both directions first so that we never add only half of a two-way road
        if (roads.contains(roadKey(v, w)) || roads.contains(roadKey(w, v))) {
            throw new IllegalArgumentException("A road between " + nameOf(v) + " and " + nameOf(w) + " already exists.");
        }
        addRoad(a, b, distanceKm);
        addRoad(b, a, distanceKm);
    }

    /**
     * Removes the one-way road from -> to.
     * @return true if a road was removed, false if no such road existed
     */
    public boolean removeRoad(String from, String to) {
        String key = roadKey(idOf(from), idOf(to));
        if (!roads.contains(key)) return false;
        roads.delete(key);
        dirty = true;
        return true;
    }

    /** Removes both directions of a street. Returns how many directed roads were removed (0, 1 or 2). */
    public int removeTwoWayRoad(String a, String b) {
        int removed = 0;
        if (removeRoad(a, b)) removed++;
        if (removeRoad(b, a)) removed++;
        return removed;
    }

    public boolean hasRoad(String from, String to) {
        return roads.contains(roadKey(idOf(from), idOf(to)));
    }

    /** Length of the road v -> w, or +infinity if there is no such road. O(1) average. */
    public double roadDistance(int v, int w) {
        Road r = roads.get(roadKey(v, w));
        return r == null ? Double.POSITIVE_INFINITY : r.getDistanceKm();
    }

    /** Number of directed roads (edges). A two-way street counts as 2. */
    public int roadCount() {
        return roads.size();
    }

    /** All roads leaving a location, sorted by destination name. */
    public List<Road> roadsFrom(String name) {
        int v = idOf(name);
        List<Road> result = new ArrayList<>();
        for (DirectedEdge e : graph().adj(v)) {
            result.add(new Road(nameOf(e.from()), nameOf(e.to()), e.weight()));
        }
        result.sort(Comparator.comparing(Road::getTo));
        return result;
    }

    /** All directed roads (unordered). */
    public List<Road> allRoads() {
        List<Road> result = new ArrayList<>();
        for (String key : roads.keys()) result.add(roads.get(key));
        return result;
    }

    // ------------------------------------------------------------------ graph

    /**
     * The algs4 EdgeWeightedDigraph for this map. Rebuilt from the road table only
     * if the map changed since the last call (lazy rebuild, O(V + E)).
     */
    public EdgeWeightedDigraph graph() {
        rebuildIfDirty();
        return graph;
    }

    /**
     * The same map as an unweighted algs4 Digraph (road lengths ignored).
     * Needed because BreadthFirstDirectedPaths works on Digraph, not on EdgeWeightedDigraph.
     */
    public Digraph unweightedGraph() {
        rebuildIfDirty();
        return unweighted;
    }

    private void rebuildIfDirty() {
        if (!dirty && graph != null) return;
        EdgeWeightedDigraph g = new EdgeWeightedDigraph(idToName.size());
        Digraph d = new Digraph(idToName.size());
        for (String key : roads.keys()) {
            Road r = roads.get(key);
            int v = idOf(r.getFrom());
            int w = idOf(r.getTo());
            g.addEdge(new DirectedEdge(v, w, r.getDistanceKm()));
            d.addEdge(v, w);
        }
        graph = g;
        unweighted = d;
        dirty = false;
    }

    // ------------------------------------------------------------------ helpers

    private static String roadKey(int v, int w) {
        return v + "->" + w;
    }

    private static String normalize(String name) {
        return name.trim().toLowerCase();
    }

    private static String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Location name must not be empty.");
        }
        if (name.contains(",")) {
            throw new IllegalArgumentException("Location name must not contain a comma.");
        }
        String clean = name.trim();
        if (clean.matches("\\d+")) {
            throw new IllegalArgumentException("Location name must not be only a number (numbers are used to pick from the list).");
        }
        return clean;
    }
}
