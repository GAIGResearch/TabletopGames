package games.railwayrivals.gui;

import core.components.grid.HexCoord;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.RailwayRivalsMap;
import games.railwayrivals.components.Ferry;
import games.railwayrivals.components.Route;
import games.railwayrivals.components.Side;
import games.railwayrivals.components.Town;
import gui.HexLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.IntFunction;

class RailwayRivalsMapView extends JComponent {

    private static final int MAX_WIDTH = 900, MAX_HEIGHT = 830, MARGIN = 8, FERRY_RADIUS = 7;
    private static final Color SEA = new Color(165, 205, 235), LAND = new Color(232, 238, 212), HILL = new Color(214, 178, 122),
            FOREIGN = new Color(214, 210, 214), RIVER = new Color(40, 110, 215), GRID = new Color(150, 150, 140),
            TOWN = new Color(190, 0, 0), ROUTE = new Color(255, 225, 0, 190);

    private final RailwayRivalsMap map;
    private final HexLayout layout;
    private final IntFunction<String> hexToolTips, ferryToolTips;
    private final Map<HexCoord, Integer> hexAt = new HashMap<>();
    private RailwayRivalsGameState state;
    private Map<Integer, Color> hexOutlines = Map.of(), ferryOutlines = Map.of();
    private Map<Integer, Integer> costs = Map.of();
    // the route to pick out, or null
    private Route highlighted;

    /**
     * @param hexToolTips   the tooltip for each hex
     * @param ferryToolTips the tooltip for each ferry, by its index
     */
    RailwayRivalsMapView(RailwayRivalsGameState state, IntFunction<String> hexToolTips, IntFunction<String> ferryToolTips) {
        this.state = state;
        this.map = state.getMap();
        this.hexToolTips = hexToolTips;
        this.ferryToolTips = ferryToolTips;
        List<HexCoord> positions = new ArrayList<>();
        for (int hex = 0; hex < map.nHexes(); hex++) {
            positions.add(map.position(hex));
            hexAt.put(map.position(hex), hex);
        }
        // a flat-topped map is laid out in rows, and then x and y are exchanged
        boolean flat = map.isFlatTopped();
        int across = flat ? MAX_HEIGHT : MAX_WIDTH, down = flat ? MAX_WIDTH : MAX_HEIGHT;
        double size = HexLayout.fitting(positions, across, down, MARGIN, Double.MAX_VALUE).size();
        HexLayout atOrigin = new HexLayout(size, 0, 0);
        Rectangle2D bounds = null;
        for (HexCoord position : positions) {
            Rectangle2D hex = atOrigin.outline(position, size).getBounds2D();
            bounds = bounds == null ? hex : bounds.createUnion(hex);
        }
        layout = new HexLayout(size, MARGIN - bounds.getX(), MARGIN - bounds.getY());
        int width = (int) Math.ceil(bounds.getWidth()) + 2 * MARGIN, height = (int) Math.ceil(bounds.getHeight()) + 2 * MARGIN;
        Dimension dimension = flat ? new Dimension(height, width) : new Dimension(width, height);
        setPreferredSize(dimension);
        setMinimumSize(dimension);
        setMaximumSize(dimension);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void update(RailwayRivalsGameState state) {
        this.state = state;
        repaint();
    }

    /**
     * @param costs the number to print in each hex that can be built into
     */
    void setClickable(Map<Integer, Color> hexOutlines, Map<Integer, Integer> costs, Map<Integer, Color> ferryOutlines) {
        this.hexOutlines = hexOutlines;
        this.costs = costs;
        this.ferryOutlines = ferryOutlines;
        repaint();
    }

    void highlight(Route route) {
        highlighted = route;
        repaint();
    }

    /**
     * The hex at this point, or -1 if there is none.
     */
    int hexAt(Point point) {
        HexCoord position = map.isFlatTopped() ? layout.hexAt(point.y, point.x) : layout.hexAt(point.x, point.y);
        return hexAt.getOrDefault(position, -1);
    }

    /**
     * The index of the ferry whose sign is at this point, or -1 if there is none.
     */
    int ferryAt(Point point) {
        for (Ferry ferry : map.ferries())
            if (shapeOf(ferry).contains(point)) return ferry.index();
        return -1;
    }

    Shape shapeOf(int hex) {
        return onScreen(layout.outline(map.position(hex), layout.size()));
    }

    Shape shapeOf(Ferry ferry) {
        Point2D a = centre(ferry.homeHex()), b = centre(ferry.foreignHex());
        // near the home port, where no two are close together
        return circle(a.getX() + 0.3 * (b.getX() - a.getX()), a.getY() + 0.3 * (b.getY() - a.getY()), FERRY_RADIUS);
    }

    private static Shape circle(double x, double y, double radius) {
        return new Ellipse2D.Double(x - radius, y - radius, 2 * radius, 2 * radius);
    }

    private Shape onScreen(Shape shape) {
        return map.isFlatTopped() ? new AffineTransform(0, 1, 1, 0, 0, 0).createTransformedShape(shape) : shape;
    }

    private Point2D centre(int hex) {
        Point2D centre = layout.centre(map.position(hex));
        return map.isFlatTopped() ? new Point2D.Double(centre.getY(), centre.getX()) : centre;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int ferry = ferryAt(e.getPoint());
        if (ferry != -1) return ferryToolTips.apply(ferry);
        int hex = hexAt(e.getPoint());
        return hex == -1 ? null : hexToolTips.apply(hex);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(SEA);
        g.fillRect(0, 0, getWidth(), getHeight());
        drawLand(g);
        drawCosts(g);
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.getEntry(p) != null) drawRoute(g, state.getEntry(p), translucent(RailwayRivalsArt.playerColour(p)), 11);
        if (highlighted != null) drawRoute(g, highlighted, ROUTE, 11);
        drawFerries(g);
        for (Side side : map.sides())
            drawTrack(g, side);
        drawOutlines(g);
        drawTowns(g);
        g.dispose();
    }

    private static Color translucent(Color colour) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 90);
    }

    private void drawLand(Graphics2D g) {
        for (int hex = 0; hex < map.nHexes(); hex++) {
            Shape shape = shapeOf(hex);
            g.setColor(map.isForeign(hex) ? FOREIGN : map.isHill(hex) ? HILL : LAND);
            g.fill(shape);
            g.setStroke(new BasicStroke(0.8f));
            g.setColor(GRID);
            g.draw(shape);
        }
        g.setColor(RIVER);
        for (int hex = 0; hex < map.nHexes(); hex++)
            for (HexCoord position : map.position(hex).neighbours()) {
                Integer next = hexAt.get(position);
                if (next == null || next < hex || map.isForeign(hex) && map.isForeign(next)) continue;
                Side side = map.side(hex, next);
                // water that track cannot cross is wider than a river
                if (side != null && !side.river()) continue;
                g.setStroke(new BasicStroke(side == null ? 6 : 3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(edge(hex, next));
            }
        drawCountries(g);
    }

    /**
     * The line between two adjacent hexes.
     */
    private Line2D edge(int a, int b) {
        Point2D from = centre(a), to = centre(b);
        double x = (from.getX() + to.getX()) / 2, y = (from.getY() + to.getY()) / 2;
        double length = from.distance(to), half = layout.size() / 2;
        double dx = -(to.getY() - from.getY()) / length * half, dy = (to.getX() - from.getX()) / length * half;
        return new Line2D.Double(x - dx, y - dy, x + dx, y + dy);
    }

    private void drawCountries(Graphics2D g) {
        Map<String, List<Integer>> hexes = new TreeMap<>();
        for (int hex = 0; hex < map.nHexes(); hex++)
            if (map.isForeign(hex)) hexes.computeIfAbsent(map.country(hex), c -> new ArrayList<>()).add(hex);
        g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 13));
        hexes.forEach((country, in) -> {
            double x = in.stream().mapToDouble(hex -> centre(hex).getX()).average().orElseThrow();
            double y = in.stream().mapToDouble(hex -> centre(hex).getY()).average().orElseThrow();
            // on the hex of the country that is nearest to the middle of it
            Point2D middle = in.stream().map(this::centre).min(Comparator.comparingDouble(c -> c.distance(x, y))).orElseThrow();
            double half = g.getFontMetrics().stringWidth(country) / 2.0 + 2;
            RailwayRivalsArt.drawText(g, country, Math.max(half, Math.min(getWidth() - half, middle.getX())), middle.getY(),
                    Color.DARK_GRAY);
        });
    }

    private void drawCosts(Graphics2D g) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        costs.forEach((hex, cost) -> RailwayRivalsArt.drawText(g, String.valueOf(cost), centre(hex).getX(), centre(hex).getY(),
                Color.DARK_GRAY));
    }

    private void drawRoute(Graphics2D g, Route route, Color colour, float width) {
        Path2D path = new Path2D.Double();
        for (int hex : route.hexes()) {
            if (path.getCurrentPoint() == null) path.moveTo(centre(hex).getX(), centre(hex).getY());
            else path.lineTo(centre(hex).getX(), centre(hex).getY());
        }
        g.setColor(colour);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }

    private void drawFerries(Graphics2D g) {
        for (Ferry ferry : map.ferries()) {
            int owner = state.getFerryOwner(ferry);
            Color colour = owner == RailwayRivalsGameState.NOT_OWNED ? Color.GRAY : RailwayRivalsArt.playerColour(owner);
            g.setColor(colour);
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]{5, 3}, 0));
            g.draw(new Line2D.Double(centre(ferry.homeHex()), centre(ferry.foreignHex())));
            Shape sign = shapeOf(ferry);
            g.fill(sign);
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(ferryOutlines.getOrDefault(ferry.index(), Color.WHITE));
            g.draw(sign);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            Rectangle2D bounds = sign.getBounds2D();
            g.drawString("F", (float) bounds.getCenterX() - 3, (float) bounds.getCenterY() + 4);
        }
    }

    /**
     * Draws the lines of all the players side by side.
     */
    private void drawTrack(Graphics2D g, Side side) {
        List<Integer> owners = new ArrayList<>();
        for (int p = 0; p < state.getNPlayers(); p++)
            if (state.hasTrack(p, side)) owners.add(p);
        Point2D a = centre(side.a()), b = centre(side.b());
        float width = owners.size() > 3 ? 2 : 3;
        double length = a.distance(b), acrossX = -(b.getY() - a.getY()) / length, acrossY = (b.getX() - a.getX()) / length;
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < owners.size(); i++) {
            double offset = (i - (owners.size() - 1) / 2.0) * (width + 0.5);
            g.setColor(RailwayRivalsArt.playerColour(owners.get(i)));
            g.draw(new Line2D.Double(a.getX() + acrossX * offset, a.getY() + acrossY * offset,
                    b.getX() + acrossX * offset, b.getY() + acrossY * offset));
        }
    }

    private void drawOutlines(Graphics2D g) {
        g.setStroke(new BasicStroke(2.2f));
        hexOutlines.forEach((hex, colour) -> {
            g.setColor(colour);
            g.draw(onScreen(layout.outline(map.position(hex), layout.size() - 1.5)));
        });
    }

    /**
     * Draws the name below the middle of the hex, and inside the map.
     */
    private void drawName(Graphics2D g, String name, int hex, Color colour) {
        double half = g.getFontMetrics().stringWidth(name) / 2.0 + 2;
        RailwayRivalsArt.drawText(g, name, Math.max(half, Math.min(getWidth() - half, centre(hex).getX())),
                centre(hex).getY() + 10, colour);
    }

    private void drawTowns(Graphics2D g) {
        Set<Integer> ends = new HashSet<>();
        if (state.getCurrentRun() != null) {
            ends.addAll(map.destinationHexes(state.getCurrentRun().from()));
            ends.addAll(map.destinationHexes(state.getCurrentRun().to()));
        }
        for (int hex : ends) {
            g.setColor(Color.MAGENTA);
            g.setStroke(new BasicStroke(3));
            g.draw(circle(centre(hex).getX(), centre(hex).getY(), layout.size() * 0.75));
        }
        g.setColor(TOWN);
        for (Town town : map.towns())
            g.fill(circle(centre(town.hex()).getX(), centre(town.hex()).getY(), 4.5));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        for (Ferry ferry : map.ferries())
            if (!map.isTown(ferry.homeHex())) drawName(g, ferry.homePort(), ferry.homeHex(), Color.DARK_GRAY);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        for (Town town : map.towns())
            drawName(g, town.name(), town.hex(), TOWN.darker());
        for (int p = 0; p < state.getNPlayers(); p++) {
            int start = state.getStartHex(p);
            if (start == RailwayRivalsGameState.NOT_STARTED) continue;
            // players who start in the same place have rings one inside the other
            g.setColor(RailwayRivalsArt.playerColour(p));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(circle(centre(start).getX(), centre(start).getY(), 5.5 + 1.5 * p));
        }
    }
}
