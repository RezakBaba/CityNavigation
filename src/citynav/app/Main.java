package citynav.app;

import citynav.graph.CityMap;
import citynav.io.MapFileIO;
import citynav.model.Road;
import citynav.model.Route;
import citynav.service.RouteService;
import citynav.tools.Benchmark;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Console (menu-driven) user interface of the Smart City Navigation System.
 *
 * Usage:  java -cp "bin;lib/algs4.jar" citynav.app.Main [mapFile]
 *         (default map file: data/novagrad.txt)
 */
public class Main {

    private static final String DEFAULT_MAP = "data/novagrad.txt";
    /** Start with -Dcitynav.echo=true when input comes from a file, so the recorded output shows what was typed. */
    private static final boolean ECHO_INPUT = Boolean.getBoolean("citynav.echo");

    private final Scanner in = new Scanner(System.in);
    private CityMap map = new CityMap();
    private RouteService routes = new RouteService(map);
    private String currentFile = "(none)";

    public static void main(String[] args) {
        Main app = new Main();
        app.load(args.length > 0 ? args[0] : DEFAULT_MAP);
        app.run();
    }

    private void run() {
        while (true) {
            printMenu();
            String choice = readLine("Choose an option: ");
            if (choice == null) return;           // end of input
            try {
                switch (choice) {
                    case "1":  listLocations(); break;
                    case "2":  shortestRoute(); break;
                    case "3":  fewestRoadsRoute(); break;
                    case "4":  compareRoute(); break;
                    case "5":  compareAllPairs(); break;
                    case "6":  showRoadsFrom(); break;
                    case "7":  addRoad(); break;
                    case "8":  removeRoad(); break;
                    case "9":  addLocation(); break;
                    case "10": loadFromFile(); break;
                    case "11": saveToFile(); break;
                    case "12": Benchmark.runQuick(); break;
                    case "0":  System.out.println("Goodbye!"); return;
                    default:   System.out.println("Unknown option, please enter a number from the menu.");
                }
            } catch (IllegalArgumentException e) {
                // invalid user input (unknown location, bad distance, duplicate road, ...)
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("================ SMART CITY NAVIGATION ================");
        System.out.printf("Map: %s  |  %d locations, %d directed roads%n",
                currentFile, map.locationCount(), map.roadCount());
        System.out.println("-------------------------------------------------------");
        System.out.println(" 1. List all locations");
        System.out.println(" 2. Shortest route (Dijkstra)");
        System.out.println(" 3. Route with fewest roads (BFS)");
        System.out.println(" 4. Compare Dijkstra vs BFS for one trip");
        System.out.println(" 5. Compare Dijkstra vs BFS for ALL trips (summary)");
        System.out.println(" 6. Show roads leaving a location");
        System.out.println(" 7. Add a road");
        System.out.println(" 8. Remove a road");
        System.out.println(" 9. Add a location");
        System.out.println("10. Load map from file");
        System.out.println("11. Save map to file");
        System.out.println("12. Quick performance benchmark");
        System.out.println(" 0. Exit");
    }

    // ------------------------------------------------------------------ menu actions

    private void listLocations() {
        List<String> names = map.locations();
        if (names.isEmpty()) {
            System.out.println("The map has no locations.");
            return;
        }
        System.out.println("Locations (" + names.size() + "):");
        for (int i = 0; i < names.size(); i++) {
            System.out.printf("  %2d. %-22s (%d roads out)%n", i + 1, names.get(i), map.graph().outdegree(i));
        }
    }

    private void shortestRoute() {
        String from = readLocation("Start location: ");
        String to = readLocation("Destination:    ");
        printRoute(routes.shortestRoute(from, to));
    }

    private void fewestRoadsRoute() {
        String from = readLocation("Start location: ");
        String to = readLocation("Destination:    ");
        printRoute(routes.fewestRoadsRoute(from, to));
    }

    private void compareRoute() {
        String from = readLocation("Start location: ");
        String to = readLocation("Destination:    ");
        Route[] r = routes.compare(from, to);
        Route dijkstra = r[0];
        Route bfs = r[1];
        System.out.println();
        System.out.printf("%-20s | %-12s | %-9s | %s%n", "Algorithm", "Distance", "Segments", "Time");
        System.out.println("---------------------+--------------+-----------+-----------");
        printRow(dijkstra);
        printRow(bfs);
        System.out.println();
        System.out.println("Dijkstra route: " + dijkstra.pathAsString());
        System.out.println("BFS route:      " + bfs.pathAsString());
        if (dijkstra.exists() && bfs.exists()) {
            double extra = bfs.getTotalDistanceKm() - dijkstra.getTotalDistanceKm();
            if (extra > 1e-9) {
                System.out.printf("-> BFS uses %d road(s) instead of %d, but is %.2f km LONGER.%n",
                        bfs.getSegments(), dijkstra.getSegments(), extra);
                System.out.println("   BFS minimises the number of roads, not the distance.");
            } else {
                System.out.println("-> Both algorithms found a route of the same length.");
            }
        }
    }

    private void compareAllPairs() {
        System.out.println("Running Dijkstra and BFS from every location...");
        System.out.println(routes.compareAllPairs());
    }

    private void showRoadsFrom() {
        String from = readLocation("Location: ");
        List<Road> out = map.roadsFrom(from);
        if (out.isEmpty()) {
            System.out.println("No roads leave " + from + ".");
            return;
        }
        System.out.println("Roads leaving " + from + ":");
        for (Road r : out) {
            System.out.printf("  -> %-22s %6.2f km%n", r.getTo(), r.getDistanceKm());
        }
    }

    private void addRoad() {
        String from = readLocation("From: ");
        String to = readLocation("To:   ");
        double km = readPositiveDouble("Distance in km: ");
        boolean twoWay = readYesNo("Two-way street? (y/n): ");
        if (twoWay) map.addTwoWayRoad(from, to, km);
        else        map.addRoad(from, to, km);
        System.out.println("Road added. Routes will now use the updated map.");
    }

    private void removeRoad() {
        String from = readLocation("From: ");
        String to = readLocation("To:   ");
        boolean both = readYesNo("Remove both directions? (y/n): ");
        int removed = both ? map.removeTwoWayRoad(from, to) : (map.removeRoad(from, to) ? 1 : 0);
        if (removed == 0) System.out.println("There is no such road.");
        else System.out.println(removed + " directed road(s) removed. Routes will now use the updated map.");
    }

    private void addLocation() {
        String name = readLine("Name of the new location: ");
        if (name == null) return;
        if (map.addLocation(name)) System.out.println("Location added. Use option 7 to connect it with roads.");
        else System.out.println("A location with that name already exists.");
    }

    private void loadFromFile() {
        String file = readLine("File name [" + DEFAULT_MAP + "]: ");
        if (file == null) return;
        load(file.isEmpty() ? DEFAULT_MAP : file);
    }

    private void saveToFile() {
        String file = readLine("File name: ");
        if (file == null || file.isEmpty()) {
            System.out.println("No file name given.");
            return;
        }
        try {
            MapFileIO.save(map, file);
            System.out.println("Map saved to " + file);
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ helpers

    private void load(String file) {
        try {
            CityMap loaded = MapFileIO.load(file);
            map = loaded;
            routes = new RouteService(map);
            currentFile = file;
            System.out.printf("Loaded %s: %d locations, %d directed roads.%n",
                    file, map.locationCount(), map.roadCount());
        } catch (IOException e) {
            System.out.println("Could not load map: " + e.getMessage());
        }
    }

    private void printRoute(Route r) {
        System.out.println();
        if (!r.exists()) {
            System.out.println(r.getAlgorithm() + ": there is NO route between these locations.");
            return;
        }
        System.out.println(r.getAlgorithm() + " route:");
        List<String> stops = r.getStops();
        for (int i = 0; i < stops.size(); i++) {
            System.out.printf("  %2d. %s%n", i + 1, stops.get(i));
        }
        System.out.printf("Total distance: %.2f km   Road segments: %d%n", r.getTotalDistanceKm(), r.getSegments());
    }

    private void printRow(Route r) {
        String dist = r.exists() ? String.format("%.2f km", r.getTotalDistanceKm()) : "no route";
        System.out.printf("%-20s | %-12s | %-9d | %.3f ms%n",
                r.getAlgorithm(), dist, r.getSegments(), r.getComputeTimeNanos() / 1e6);
    }

    /** Reads a location by number (from option 1) or by name; asks again until valid. */
    private String readLocation(String prompt) {
        if (map.locationCount() == 0) throw new IllegalArgumentException("The map has no locations.");
        while (true) {
            String s = readLine(prompt);
            if (s == null) throw new IllegalArgumentException("No input.");
            if (s.matches("\\d+")) {
                int idx = Integer.parseInt(s) - 1;
                if (idx >= 0 && idx < map.locationCount()) return map.nameOf(idx);
            } else if (map.hasLocation(s)) {
                return map.nameOf(map.idOf(s));
            }
            System.out.println("  Unknown location \"" + s + "\". Type a name or a number (see option 1).");
        }
    }

    private double readPositiveDouble(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (s == null) throw new IllegalArgumentException("No input.");
            try {
                double d = Double.parseDouble(s.replace(',', '.'));
                if (d > 0 && !Double.isInfinite(d)) return d;
            } catch (NumberFormatException ignored) {
                // fall through
            }
            System.out.println("  Please enter a positive number, e.g. 2.5");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (s == null) throw new IllegalArgumentException("No input.");
            if (s.equalsIgnoreCase("y") || s.equalsIgnoreCase("yes")) return true;
            if (s.equalsIgnoreCase("n") || s.equalsIgnoreCase("no")) return false;
            System.out.println("  Please answer y or n.");
        }
    }

    /** Reads one trimmed line, or null at end of input. */
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return null;
        String line = in.nextLine().trim();
        if (ECHO_INPUT) System.out.println(line);   // makes recorded sessions readable
        return line;
    }
}
