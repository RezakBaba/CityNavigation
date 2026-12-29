package citynav.model;

import java.util.Collections;
import java.util.List;

/**
 * The result of a route query: the ordered list of locations visited,
 * the total distance and the number of road segments.
 *
 * Immutable value object.
 */
public final class Route {

    private final String algorithm;
    private final List<String> stops;   // empty if no route exists
    private final double totalDistanceKm;
    private final long computeTimeNanos;

    public Route(String algorithm, List<String> stops, double totalDistanceKm, long computeTimeNanos) {
        this.algorithm = algorithm;
        this.stops = Collections.unmodifiableList(stops);
        this.totalDistanceKm = totalDistanceKm;
        this.computeTimeNanos = computeTimeNanos;
    }

    /** Creates a result that says "there is no route". */
    public static Route none(String algorithm, long computeTimeNanos) {
        return new Route(algorithm, Collections.<String>emptyList(), Double.POSITIVE_INFINITY, computeTimeNanos);
    }

    public boolean exists() {
        return !stops.isEmpty();
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public List<String> getStops() {
        return stops;
    }

    public double getTotalDistanceKm() {
        return totalDistanceKm;
    }

    /** Number of road segments (edges) on the route. */
    public int getSegments() {
        return exists() ? stops.size() - 1 : 0;
    }

    public long getComputeTimeNanos() {
        return computeTimeNanos;
    }

    /** "A -> B -> C" */
    public String pathAsString() {
        if (!exists()) return "(no route)";
        return String.join(" -> ", stops);
    }

    @Override
    public String toString() {
        if (!exists()) return algorithm + ": no route found";
        return String.format("%s: %s | %.2f km | %d road segment(s)",
                algorithm, pathAsString(), totalDistanceKm, getSegments());
    }
}
