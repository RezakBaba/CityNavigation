package citynav.model;

/**
 * A single directed road segment between two named locations.
 * A two-way street is stored as two Road objects (one per direction).
 *
 * Immutable value object.
 */
public final class Road {

    private final String from;
    private final String to;
    private final double distanceKm;

    public Road(String from, String to, double distanceKm) {
        this.from = from;
        this.to = to;
        this.distanceKm = distanceKm;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    @Override
    public String toString() {
        return String.format("%s -> %s (%.2f km)", from, to, distanceKm);
    }
}
