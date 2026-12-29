package citynav.service;

/**
 * Statistics collected when Dijkstra and BFS are run on many start/destination pairs.
 */
public class ComparisonSummary {

    private int pairs;
    private int bfsLonger;            // pairs where the BFS route is longer in km
    private double sumDijkstraKm;
    private double sumBfsKm;
    private double sumDijkstraSegments;
    private double sumBfsSegments;

    // the pair where BFS is worst (largest extra distance), useful as an example
    private String worstFrom;
    private String worstTo;
    private double worstExtraKm = -1;

    private static final double EPS = 1e-9;

    void add(String from, String to, double dijkstraKm, double bfsKm, int dijkstraSegments, int bfsSegments) {
        pairs++;
        sumDijkstraKm += dijkstraKm;
        sumBfsKm += bfsKm;
        sumDijkstraSegments += dijkstraSegments;
        sumBfsSegments += bfsSegments;
        double extra = bfsKm - dijkstraKm;
        if (extra > EPS) bfsLonger++;
        if (extra > worstExtraKm) {
            worstExtraKm = extra;
            worstFrom = from;
            worstTo = to;
        }
    }

    public int getPairs() { return pairs; }
    public int getBfsLonger() { return bfsLonger; }
    public double getAvgDijkstraKm() { return pairs == 0 ? 0 : sumDijkstraKm / pairs; }
    public double getAvgBfsKm() { return pairs == 0 ? 0 : sumBfsKm / pairs; }
    public double getAvgDijkstraSegments() { return pairs == 0 ? 0 : sumDijkstraSegments / pairs; }
    public double getAvgBfsSegments() { return pairs == 0 ? 0 : sumBfsSegments / pairs; }
    public String getWorstFrom() { return worstFrom; }
    public String getWorstTo() { return worstTo; }
    public double getWorstExtraKm() { return worstExtraKm; }

    public double getBfsLongerPercent() {
        return pairs == 0 ? 0 : 100.0 * bfsLonger / pairs;
    }

    /** Average extra distance of BFS routes compared with Dijkstra, in percent. */
    public double getAvgExtraPercent() {
        return sumDijkstraKm == 0 ? 0 : 100.0 * (sumBfsKm - sumDijkstraKm) / sumDijkstraKm;
    }

    @Override
    public String toString() {
        if (pairs == 0) return "No connected pairs to compare.";
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Pairs compared ............... %d%n", pairs));
        sb.append(String.format("BFS route longer than Dijkstra  %d pairs (%.1f%%)%n", bfsLonger, getBfsLongerPercent()));
        sb.append(String.format("Average distance  Dijkstra: %.2f km   BFS: %.2f km  (BFS +%.1f%%)%n",
                getAvgDijkstraKm(), getAvgBfsKm(), getAvgExtraPercent()));
        sb.append(String.format("Average segments  Dijkstra: %.2f      BFS: %.2f%n",
                getAvgDijkstraSegments(), getAvgBfsSegments()));
        if (worstExtraKm > EPS) {
            sb.append(String.format("Biggest difference: %s -> %s (BFS is %.2f km longer)%n",
                    worstFrom, worstTo, worstExtraKm));
        }
        return sb.toString();
    }
}
