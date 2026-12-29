package citynav.io;

import citynav.graph.CityMap;
import citynav.model.Road;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Reads and writes city maps in a simple text (CSV) format:
 *
 *   # lines starting with '#' are comments, blank lines are ignored
 *   LOCATION,Name                      (optional: a location with no roads yet)
 *   From,To,DistanceKm,TWO             (two-way street  -> 2 directed roads)
 *   From,To,DistanceKm,ONE             (one-way street  -> 1 directed road)
 *
 * Locations used in road lines are created automatically.
 */
public final class MapFileIO {

    private MapFileIO() { }

    public static CityMap load(String fileName) throws IOException {
        Path path = Paths.get(fileName);
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path.toAbsolutePath());
        }
        CityMap map = new CityMap();
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                try {
                    parseLine(map, line);
                } catch (RuntimeException e) {
                    throw new IOException(path.getFileName() + ", line " + lineNo + ": " + e.getMessage(), e);
                }
            }
        }
        return map;
    }

    private static void parseLine(CityMap map, String line) {
        String[] parts = line.split(",");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();

        if (parts[0].equalsIgnoreCase("LOCATION")) {
            if (parts.length != 2) throw new IllegalArgumentException("expected: LOCATION,Name");
            map.addLocation(parts[1]);
            return;
        }
        if (parts.length != 4) {
            throw new IllegalArgumentException("expected: From,To,DistanceKm,TWO|ONE  but got \"" + line + "\"");
        }
        double km;
        try {
            km = Double.parseDouble(parts[2]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("distance is not a number: \"" + parts[2] + "\"");
        }
        map.addLocation(parts[0]);   // no effect if it already exists
        map.addLocation(parts[1]);
        String type = parts[3].toUpperCase(Locale.ROOT);
        if (type.equals("TWO"))      map.addTwoWayRoad(parts[0], parts[1], km);
        else if (type.equals("ONE")) map.addRoad(parts[0], parts[1], km);
        else throw new IllegalArgumentException("road type must be TWO or ONE, got \"" + parts[3] + "\"");
    }

    /** Saves the map. Pairs of opposite roads with the same length are written as one TWO line. */
    public static void save(CityMap map, String fileName) throws IOException {
        Path path = Paths.get(fileName);
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(path, StandardCharsets.UTF_8))) {
            out.println("# City map saved by CityNavigation");
            out.println("# From,To,DistanceKm,TWO|ONE");
            for (String name : map.locations()) out.println("LOCATION," + name);
            for (Road r : map.allRoads()) {
                int v = map.idOf(r.getFrom());
                int w = map.idOf(r.getTo());
                double back = map.roadDistance(w, v);
                boolean twoWay = back == r.getDistanceKm();
                if (twoWay && v > w) continue;  // the other direction writes this street
                out.println(r.getFrom() + "," + r.getTo() + ","
                        + String.format(Locale.ROOT, "%.3f", r.getDistanceKm()) + "," + (twoWay ? "TWO" : "ONE"));
            }
        }
    }
}
