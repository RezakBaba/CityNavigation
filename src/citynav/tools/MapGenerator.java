package citynav.tools;

import citynav.graph.CityMap;
import citynav.io.MapFileIO;
import edu.princeton.cs.algs4.StdRandom;

import java.io.IOException;

/**
 * DATASET GENERATOR - creates random but realistic city maps of any size.
 *
 * How a city is generated:
 *   - Locations are placed on a grid (about 0.5 km apart) with random jitter,
 *     like the blocks of a real city.
 *   - First a "snake" path through all grid cells is added (guarantees that the
 *     whole city is connected), then the remaining grid streets, then random local
 *     shortcuts (diagonal or "avenue" roads up to 3 blocks long).
 *   - Road length = straight-line distance x a random detour factor (1.0 - 1.6).
 *   - All generated streets are two-way; if E is odd, the last road is one-way.
 *
 * Usage:  java -cp "bin;lib/algs4.jar" citynav.tools.MapGenerator V E outputFile [seed]
 *   V = number of locations, E = number of DIRECTED roads (must be >= 2(V-1))
 */
public final class MapGenerator {

    private static final double BLOCK_KM = 0.5;

    private MapGenerator() { }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            System.out.println("Usage: MapGenerator V E outputFile [seed]");
            return;
        }
        int V = Integer.parseInt(args[0]);
        int E = Integer.parseInt(args[1]);
        long seed = args.length > 3 ? Long.parseLong(args[3]) : 42L;
        CityMap map = generate(V, E, seed);
        MapFileIO.save(map, args[2]);
        System.out.printf("Generated %s: %d locations, %d directed roads (seed %d)%n",
                args[2], map.locationCount(), map.roadCount(), seed);
    }

    public static CityMap generate(int V, int E, long seed) {
        if (V < 2) throw new IllegalArgumentException("V must be at least 2");
        if (E < 2 * (V - 1)) throw new IllegalArgumentException("E must be at least 2(V-1) so the city is connected");
        long maxE = (long) V * (V - 1);
        if (E > maxE) throw new IllegalArgumentException("E is larger than the number of possible roads");

        StdRandom.setSeed(seed);
        int cols = (int) Math.ceil(Math.sqrt(V));
        double[] x = new double[V];
        double[] y = new double[V];
        CityMap map = new CityMap();
        for (int i = 0; i < V; i++) {
            x[i] = (i % cols) * BLOCK_KM + StdRandom.uniformDouble(-0.15, 0.15);
            y[i] = (i / cols) * BLOCK_KM + StdRandom.uniformDouble(-0.15, 0.15);
            map.addLocation("L" + i);
        }

        Builder b = new Builder(map, x, y, E);

        // 1. snake path: row 0 left->right, row 1 right->left, ... (connects every location)
        int prev = -1;
        int rows = (V + cols - 1) / cols;
        for (int r = 0; r < rows && !b.full(); r++) {
            for (int k = 0; k < cols; k++) {
                int c = (r % 2 == 0) ? k : cols - 1 - k;
                int v = r * cols + c;
                if (v >= V) continue;
                if (prev != -1) b.connect(prev, v);
                prev = v;
            }
        }
        // 2. the remaining grid streets (vertical and horizontal neighbours)
        for (int v = 0; v < V && !b.full(); v++) {
            if (v % cols + 1 < cols && v + 1 < V) b.connect(v, v + 1);
            if (v + cols < V && !b.full()) b.connect(v, v + cols);
        }
        // 3. random local shortcuts until E directed roads exist
        int attempts = 0;
        while (!b.full() && attempts < 50L * E) {
            attempts++;
            int v = StdRandom.uniformInt(V);
            int dx = StdRandom.uniformInt(-3, 4);
            int dy = StdRandom.uniformInt(-3, 4);
            int c = v % cols + dx;
            int r = v / cols + dy;
            if (c < 0 || c >= cols || r < 0) continue;
            int w = r * cols + c;
            if (w >= V || w == v) continue;
            b.connect(v, w);
        }
        // 4. fallback for very dense requests: any random pair
        while (!b.full()) {
            int v = StdRandom.uniformInt(V);
            int w = StdRandom.uniformInt(V);
            if (v != w) b.connect(v, w);
        }
        return map;
    }

    /** Small helper that adds roads until the requested number of directed roads is reached. */
    private static final class Builder {
        private final CityMap map;
        private final double[] x;
        private final double[] y;
        private final int targetE;

        Builder(CityMap map, double[] x, double[] y, int targetE) {
            this.map = map;
            this.x = x;
            this.y = y;
            this.targetE = targetE;
        }

        boolean full() {
            return map.roadCount() >= targetE;
        }

        void connect(int v, int w) {
            String a = "L" + v;
            String b = "L" + w;
            boolean vw = map.hasRoad(a, b);
            boolean wv = map.hasRoad(b, a);
            double km = length(v, w);
            if (!vw && !full()) map.addRoad(a, b, km);
            if (!wv && !full()) map.addRoad(b, a, km);
        }

        private double length(int v, int w) {
            double straight = Math.hypot(x[v] - x[w], y[v] - y[w]);
            double km = straight * StdRandom.uniformDouble(1.0, 1.6);
            return Math.max(0.05, Math.round(km * 1000) / 1000.0);
        }
    }
}
