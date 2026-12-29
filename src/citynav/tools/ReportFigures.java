package citynav.tools;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the figures used in the technical report (plain Java2D, no extra libraries):
 *   docs/figures/benchmark_chart.png  - execution time vs. number of locations
 *   docs/figures/uml_class_diagram.png - UML class diagram of the project
 *
 * Usage: java -cp "bin;lib/algs4.jar" citynav.tools.ReportFigures [benchmarkCsv] [outputDir]
 */
public final class ReportFigures {

    private static final Color INK = new Color(0x1f, 0x29, 0x37);
    private static final Color GRID = new Color(0xe5, 0xe7, 0xeb);
    private static final Color[] SERIES = {
            new Color(0x25, 0x63, 0xeb),   // BFS - blue
            new Color(0xdc, 0x26, 0x26),   // Dijkstra own - red
            new Color(0x05, 0x96, 0x69)    // Dijkstra algs4 - green
    };

    private ReportFigures() { }

    public static void main(String[] args) throws IOException {
        String csv = args.length > 0 ? args[0] : "results/benchmark_results.csv";
        String outDir = args.length > 1 ? args[1] : "docs/figures";
        Files.createDirectories(Paths.get(outDir));
        drawChart(csv, outDir + "/benchmark_chart.png");
        drawUml(outDir + "/uml_class_diagram.png");
        System.out.println("Figures written to " + outDir);
    }

    // ================================================================ chart

    private static void drawChart(String csvFile, String out) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(csvFile));
        List<double[]> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) continue;
            String[] p = lines.get(i).split(",");
            rows.add(new double[] {Double.parseDouble(p[0]), Double.parseDouble(p[2]),
                    Double.parseDouble(p[3]), Double.parseDouble(p[4])});
        }
        int W = 1100, H = 650, left = 90, right = 260, top = 60, bottom = 80;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = setup(img);

        double maxX = 0, maxY = 0;
        for (double[] r : rows) {
            maxX = Math.max(maxX, r[0]);
            for (int k = 1; k <= 3; k++) maxY = Math.max(maxY, r[k]);
        }
        maxY = niceCeil(maxY);
        int pw = W - left - right, ph = H - top - bottom;

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.setColor(INK);
        g.drawString("Dijkstra vs. BFS: time of one single-source run (E = 4V)", left, 35);

        // grid + axis labels
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        for (int i = 0; i <= 5; i++) {
            double v = maxY * i / 5;
            int y = top + ph - (int) (ph * i / 5.0);
            g.setColor(GRID);
            g.drawLine(left, y, left + pw, y);
            g.setColor(INK);
            String s = String.format("%.1f", v);
            g.drawString(s, left - 10 - g.getFontMetrics().stringWidth(s), y + 5);
        }
        for (double[] r : rows) {
            int x = left + (int) (pw * r[0] / maxX);
            g.setColor(GRID);
            g.drawLine(x, top, x, top + ph);
            if (r[0] >= maxX / 16) {     // avoid overlapping labels for the smallest sizes
                g.setColor(INK);
                String s = (int) (r[0] / 1000) + "k";
                g.drawString(s, x - g.getFontMetrics().stringWidth(s) / 2, top + ph + 22);
            }
        }
        g.setColor(INK);
        g.drawLine(left, top + ph, left + pw, top + ph);
        g.drawLine(left, top, left, top + ph);
        g.drawString("Number of locations V", left + pw / 2 - 70, H - 25);
        Graphics2D gr = (Graphics2D) g.create();
        gr.rotate(-Math.PI / 2);
        gr.drawString("Time per run (ms)", -(top + ph / 2 + 60), 25);
        gr.dispose();

        String[] names = {"BFS (algs4)  O(V+E)", "Dijkstra (own)  O(E log V)", "Dijkstra (algs4)  O(E log V)"};
        for (int k = 1; k <= 3; k++) {
            g.setColor(SERIES[k - 1]);
            g.setStroke(new BasicStroke(3f));
            int px = -1, py = -1;
            for (double[] r : rows) {
                int x = left + (int) (pw * r[0] / maxX);
                int y = top + ph - (int) (ph * r[k] / maxY);
                if (px >= 0) g.drawLine(px, py, x, y);
                g.fillOval(x - 5, y - 5, 10, 10);
                px = x;
                py = y;
            }
            int ly = top + 20 + (k - 1) * 30;
            g.fillRect(left + pw + 25, ly - 10, 24, 6);
            g.setColor(INK);
            g.drawString(names[k - 1], left + pw + 55, ly - 2);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(out));
    }

    private static double niceCeil(double v) {
        double mag = Math.pow(10, Math.floor(Math.log10(v)));
        for (double m : new double[] {1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10}) {
            if (m * mag >= v) return m * mag;
        }
        return 10 * mag;
    }

    // ================================================================ UML

    private static final class Box {
        final String name;
        final String stereotype;
        final String[] fields;
        final String[] methods;
        final boolean library;
        int x, y, w, h;

        Box(String name, String stereotype, boolean library, String[] fields, String[] methods) {
            this.name = name;
            this.stereotype = stereotype;
            this.library = library;
            this.fields = fields;
            this.methods = methods;
        }

        int cx() { return x + w / 2; }
        int cy() { return y + h / 2; }
    }

    private static void drawUml(String out) throws IOException {
        int W = 1720, H = 1290;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = setup(img);

        Box main = new Box("Main", "app", false,
                new String[] {"- map : CityMap", "- routes : RouteService", "- in : Scanner"},
                new String[] {"+ main(args)", "- run()", "- shortestRoute()", "- compareRoute()",
                        "- addRoad() / removeRoad()", "- readLocation(prompt)"});
        Box service = new Box("RouteService", "service", false,
                new String[] {"- map : CityMap"},
                new String[] {"+ shortestRoute(from, to) : Route", "+ fewestRoadsRoute(from, to) : Route",
                        "+ findRoute(from, to, Algorithm) : Route", "+ compare(from, to) : Route[]",
                        "+ compareAllPairs() : ComparisonSummary"});
        Box summary = new Box("ComparisonSummary", "service", false,
                new String[] {"- pairs, bfsLonger : int", "- sumDijkstraKm, sumBfsKm : double"},
                new String[] {"+ getBfsLongerPercent() : double", "+ getAvgExtraPercent() : double"});
        Box cityMap = new Box("CityMap", "graph", false,
                new String[] {"- nameToId : SeparateChainingHashST<String,Integer>",
                        "- idToName : List<String>", "- roads : SeparateChainingHashST<String,Road>",
                        "- graph : EdgeWeightedDigraph", "- dirty : boolean"},
                new String[] {"+ addLocation(name) : boolean", "+ addRoad(from, to, km)",
                        "+ addTwoWayRoad(a, b, km)", "+ removeRoad(from, to) : boolean",
                        "+ roadsFrom(name) : List<Road>", "+ idOf(name) : int / nameOf(id)",
                        "+ graph() : EdgeWeightedDigraph", "+ unweightedGraph() : Digraph"});
        Box io = new Box("MapFileIO", "io", false,
                new String[] {},
                new String[] {"+ load(file) : CityMap", "+ save(map, file)"});
        Box road = new Box("Road", "model", false,
                new String[] {"- from, to : String", "- distanceKm : double"},
                new String[] {"+ getFrom() / getTo()", "+ getDistanceKm()"});
        Box route = new Box("Route", "model", false,
                new String[] {"- algorithm : String", "- stops : List<String>", "- totalDistanceKm : double"},
                new String[] {"+ exists() : boolean", "+ getSegments() : int", "+ pathAsString()"});
        Box dijkstra = new Box("DijkstraShortestPath", "algorithms - FROM SCRATCH", false,
                new String[] {"- distTo : double[]", "- edgeTo : DirectedEdge[]"},
                new String[] {"+ DijkstraShortestPath(G, s)", "- relax(e, pq)", "+ distTo(v) : double",
                        "+ hasPathTo(v) : boolean", "+ pathTo(v) : Iterable<DirectedEdge>"});
        Box heap = new Box("IndexMinHeap", "algorithms - FROM SCRATCH", false,
                new String[] {"- heap, pos : int[]", "- keys : double[]", "- n : int"},
                new String[] {"+ insert(i, key)", "+ decreaseKey(i, key)", "+ delMin() : int",
                        "+ contains(i) : boolean", "- swim(k) / sink(k)"});
        Box gen = new Box("MapGenerator", "tools", false,
                new String[] {},
                new String[] {"+ generate(V, E, seed) : CityMap", "+ main(args)"});
        Box bench = new Box("Benchmark", "tools", false,
                new String[] {},
                new String[] {"+ main(args)", "+ runQuick()"});
        Box ewd = new Box("EdgeWeightedDigraph", "algs4", true, new String[] {}, new String[] {"+ addEdge(DirectedEdge)", "+ adj(v)"});
        Box sp = new Box("DijkstraSP", "algs4", true, new String[] {}, new String[] {"+ distTo(v)", "+ pathTo(v)"});
        Box bfs = new Box("BreadthFirstDirectedPaths", "algs4", true, new String[] {}, new String[] {"+ distTo(v)", "+ pathTo(v)"});
        Box hash = new Box("SeparateChainingHashST", "algs4", true, new String[] {}, new String[] {"+ put / get / delete"});
        Box dg = new Box("Digraph", "algs4", true, new String[] {}, new String[] {"+ addEdge(v, w)"});

        Box[] all = {main, service, summary, cityMap, io, road, route, dijkstra, heap, gen, bench, ewd, sp, bfs, hash, dg};
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        for (Box b : all) measure(g, b);

        place(route, 40, 40);
        place(summary, 380, 40);
        place(sp, 720, 40);
        place(bfs, 1050, 40);
        place(main, 40, 330);
        place(service, 470, 330);
        place(dijkstra, 1000, 330);
        place(heap, 1400, 330);
        place(io, 40, 640);
        place(cityMap, 470, 620);
        place(ewd, 1000, 640);
        place(dg, 1000, 800);
        place(hash, 1000, 950);
        place(gen, 40, 800);
        place(bench, 40, 950);
        place(road, 470, 1000);

        // relationships  (from, to, label, dashed)
        arrow(g, main, service, "uses", false);
        arrow(g, main, io, "uses", false);
        arrow(g, service, cityMap, "uses", false);
        arrow(g, service, summary, "creates", true);
        arrow(g, service, route, "creates", true);
        arrow(g, service, dijkstra, "uses", false);
        arrow(g, service, sp, "uses (check)", false);
        arrow(g, service, bfs, "uses", false);
        arrow(g, dijkstra, heap, "uses", false);
        arrow(g, dijkstra, ewd, "reads", false);
        arrow(g, cityMap, road, "stores", false);
        arrow(g, cityMap, hash, "uses", false);
        arrow(g, cityMap, ewd, "builds", true);
        arrow(g, cityMap, dg, "builds", true);
        arrow(g, io, cityMap, "creates", true);
        arrow(g, gen, cityMap, "creates", true);
        arrow(g, bench, gen, "uses", false);

        for (Box b : all) drawBox(g, b);

        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(INK);
        g.drawString("UML class diagram - Smart City Navigation System", 40, H - 60);
        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.drawString("White = our classes,  yellow = written from scratch (core algorithm),  grey = algs4 library classes.  "
                + "Solid arrow = uses,  dashed arrow = creates/builds.", 40, H - 30);
        g.dispose();
        ImageIO.write(img, "png", new File(out));
    }

    private static void place(Box b, int x, int y) {
        b.x = x;
        b.y = y;
    }

    private static void measure(Graphics2D g, Box b) {
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(b.name) + 40;
        w = Math.max(w, fm.stringWidth("<<" + b.stereotype + ">>") + 30);
        for (String s : b.fields) w = Math.max(w, fm.stringWidth(s) + 20);
        for (String s : b.methods) w = Math.max(w, fm.stringWidth(s) + 20);
        b.w = Math.max(w, 180);
        int lh = fm.getHeight();
        b.h = 2 * lh + 18 + (b.fields.length == 0 ? 8 : b.fields.length * lh + 8) + b.methods.length * lh + 10;
    }

    private static void drawBox(Graphics2D g, Box b) {
        Color fill = b.library ? new Color(0xf3, 0xf4, 0xf6)
                : b.stereotype.contains("SCRATCH") ? new Color(0xfe, 0xf9, 0xc3) : Color.WHITE;
        g.setColor(fill);
        g.fillRect(b.x, b.y, b.w, b.h);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.6f));
        g.drawRect(b.x, b.y, b.w, b.h);

        FontMetrics fm = g.getFontMetrics();
        int lh = fm.getHeight();
        int y = b.y + lh;
        g.setFont(new Font("SansSerif", Font.ITALIC, 12));
        String st = "<<" + b.stereotype + ">>";
        g.drawString(st, b.cx() - g.getFontMetrics().stringWidth(st) / 2, y - 2);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        y += lh;
        g.drawString(b.name, b.cx() - g.getFontMetrics().stringWidth(b.name) / 2, y - 2);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        y += 8;
        g.drawLine(b.x, y - lh + 10, b.x + b.w, y - lh + 10);
        y += 10;
        for (String f : b.fields) {
            g.drawString(f, b.x + 10, y);
            y += lh;
        }
        if (b.fields.length == 0) y += 4;
        g.drawLine(b.x, y - lh + 6, b.x + b.w, y - lh + 6);
        y += 4;
        for (String m : b.methods) {
            g.drawString(m, b.x + 10, y);
            y += lh;
        }
    }

    /** Arrow from the border of box a to the border of box b. */
    private static void arrow(Graphics2D g, Box a, Box b, String label, boolean dashed) {
        double[] p1 = borderPoint(a, b.cx(), b.cy());
        double[] p2 = borderPoint(b, a.cx(), a.cy());
        Stroke old = g.getStroke();
        g.setColor(new Color(0x4b, 0x55, 0x63));
        g.setStroke(dashed
                ? new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {8f, 6f}, 0f)
                : new BasicStroke(1.5f));
        g.drawLine((int) p1[0], (int) p1[1], (int) p2[0], (int) p2[1]);
        g.setStroke(old);
        double ang = Math.atan2(p2[1] - p1[1], p2[0] - p1[0]);
        Polygon head = new Polygon();
        head.addPoint((int) p2[0], (int) p2[1]);
        head.addPoint((int) (p2[0] - 13 * Math.cos(ang - 0.4)), (int) (p2[1] - 13 * Math.sin(ang - 0.4)));
        head.addPoint((int) (p2[0] - 13 * Math.cos(ang + 0.4)), (int) (p2[1] - 13 * Math.sin(ang + 0.4)));
        g.fillPolygon(head);
        g.setFont(new Font("SansSerif", Font.ITALIC, 12));
        int mx = (int) ((p1[0] + p2[0]) / 2);
        int my = (int) ((p1[1] + p2[1]) / 2);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.fillRect(mx - fm.stringWidth(label) / 2 - 2, my - fm.getAscent(), fm.stringWidth(label) + 4, fm.getHeight());
        g.setColor(new Color(0x4b, 0x55, 0x63));
        g.drawString(label, mx - fm.stringWidth(label) / 2, my);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
    }

    private static double[] borderPoint(Box b, double tx, double ty) {
        double cx = b.cx(), cy = b.cy();
        double dx = tx - cx, dy = ty - cy;
        if (dx == 0 && dy == 0) return new double[] {cx, cy};
        double sx = dx == 0 ? Double.POSITIVE_INFINITY : (b.w / 2.0) / Math.abs(dx);
        double sy = dy == 0 ? Double.POSITIVE_INFINITY : (b.h / 2.0) / Math.abs(dy);
        double s = Math.min(sx, sy);
        return new double[] {cx + dx * s, cy + dy * s};
    }

    private static Graphics2D setup(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }
}
