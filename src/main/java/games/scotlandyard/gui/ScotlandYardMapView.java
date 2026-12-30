package games.scotlandyard.gui;

import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.ScotlandYardMap;
import games.scotlandyard.components.Transport;
import utilities.Vector2D;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The map of London, with the pawns on it. Every station has a taxi rank; the lower half is green at a bus stop, and
 * there is a red box at an underground station.
 */
class ScotlandYardMapView extends JComponent {

    private static final double SCALE = 0.6;
    private static final int RADIUS = 11, MARGIN = 26, PAWN_RADIUS = 8, PAWN_DISTANCE = 19;
    private static final Color LAND = new Color(236, 230, 214), POSSIBLE = new Color(150, 70, 220, 130);

    private final ScotlandYardMap map;
    private final IntFunction<String> toolTips;
    private final double left, top;
    private ScotlandYardGameState state;
    private boolean showMrX, showPossible;
    private Map<Integer, Color> outlines = Map.of();

    ScotlandYardMapView(ScotlandYardGameState state, IntFunction<String> toolTips) {
        this.state = state;
        this.map = state.getMap();
        this.toolTips = toolTips;
        List<Vector2D> positions = map.stations().stream().map(map::position).toList();
        left = positions.stream().mapToInt(Vector2D::getX).min().orElseThrow();
        top = positions.stream().mapToInt(Vector2D::getY).min().orElseThrow();
        double right = positions.stream().mapToInt(Vector2D::getX).max().orElseThrow();
        double bottom = positions.stream().mapToInt(Vector2D::getY).max().orElseThrow();
        Dimension size = new Dimension((int) ((right - left) * SCALE) + 2 * MARGIN,
                (int) ((bottom - top) * SCALE) + 2 * MARGIN);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /**
     * @param showMrX      whether to show where Mr X is
     * @param showPossible whether to mark the stations where he could be
     */
    void update(ScotlandYardGameState state, boolean showMrX, boolean showPossible) {
        this.state = state;
        this.showMrX = showMrX;
        this.showPossible = showPossible;
        repaint();
    }

    void setOutlines(Map<Integer, Color> outlines) {
        this.outlines = outlines;
        repaint();
    }

    /**
     * The station at this point, or -1 if there is none.
     */
    int stationAt(Point point) {
        for (int station : map.stations())
            if (shapeOf(station).contains(point)) return station;
        return -1;
    }

    Shape shapeOf(int station) {
        return circle(station, RADIUS);
    }

    private Shape circle(int station, double radius) {
        return new Ellipse2D.Double(x(station) - radius, y(station) - radius, 2 * radius, 2 * radius);
    }

    private double x(int station) {
        return MARGIN + (map.position(station).getX() - left) * SCALE;
    }

    private double y(int station) {
        return MARGIN + (map.position(station).getY() - top) * SCALE;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return toolTips.apply(stationAt(e.getPoint()));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(LAND);
        g.fillRect(0, 0, getWidth(), getHeight());
        drawLines(g, Transport.UNDERGROUND, 6, 3, null);
        drawLines(g, Transport.BUS, 4, -3, null);
        drawLines(g, Transport.TAXI, 2.5f, 0, null);
        drawLines(g, Transport.FERRY, 3, 0, new float[]{8, 5});
        if (showPossible) {
            g.setColor(POSSIBLE);
            for (int station : state.getPossibleStations())
                g.fill(circle(station, RADIUS + 7));
        }
        for (int station : map.stations())
            drawStation(g, station);
        g.setStroke(new BasicStroke(4));
        outlines.forEach((station, colour) -> {
            g.setColor(colour);
            g.draw(circle(station, RADIUS + 2));
        });
        for (int d = 0; d < state.getNDetectives(); d++) {
            int station = state.getDetectiveStation(d);
            Point2D side = clearestSides(station).get(0);
            drawRing(g, station, ScotlandYardArt.detectiveColour(d));
            ScotlandYardArt.drawDetective(g, d, side.getX(), side.getY(), PAWN_RADIUS);
        }
        if (showMrX) {
            // the clearest side is taken if a detective has caught him
            Point2D side = clearestSides(state.getMrXStation()).get(state.isMrXCaught() ? 1 : 0);
            if (!state.isMrXCaught()) drawRing(g, state.getMrXStation(), Color.WHITE);
            ScotlandYardArt.drawMrX(g, side.getX(), side.getY(), PAWN_RADIUS);
        }
        g.dispose();
    }

    private void drawRing(Graphics2D g, int station, Color colour) {
        g.setStroke(new BasicStroke(7));
        g.setColor(Color.BLACK);
        g.draw(circle(station, RADIUS + 2));
        g.setStroke(new BasicStroke(4.5f));
        g.setColor(colour);
        g.draw(circle(station, RADIUS + 2));
    }

    /**
     * Where to draw a pawn beside the station: the points round it, with those furthest from any other station first.
     */
    private List<Point2D> clearestSides(int station) {
        List<Point2D> sides = new ArrayList<>();
        for (int i = 0; i < 8; i++)
            sides.add(new Point2D.Double(x(station) + PAWN_DISTANCE * Math.cos(i * Math.PI / 4),
                    y(station) + PAWN_DISTANCE * Math.sin(i * Math.PI / 4)));
        sides.sort(Comparator.comparingDouble(side -> -map.stations().stream().filter(other -> other != station)
                .mapToDouble(other -> side.distance(x(other), y(other))).min().orElseThrow()));
        return sides;
    }

    /**
     * Draws the lines through the stations they pass, a little to one side so that lines along the same streets are
     * all seen.
     */
    private void drawLines(Graphics2D g, Transport transport, float width, double offset, float[] dash) {
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, dash, 0));
        g.setColor(ScotlandYardArt.colour(transport));
        for (int from : map.stations())
            for (int to : map.connections(from, transport)) {
                if (to < from) continue;
                int last = from;
                for (int passed : map.stationsPassed(from, to, transport)) {
                    drawLine(g, last, passed, offset);
                    last = passed;
                }
                drawLine(g, last, to, offset);
            }
    }

    private void drawLine(Graphics2D g, int a, int b, double offset) {
        // the same side whichever way the line is followed
        int from = Math.min(a, b), to = Math.max(a, b);
        double dx = x(to) - x(from), dy = y(to) - y(from), length = Math.hypot(dx, dy);
        double sideX = -dy / length * offset, sideY = dx / length * offset;
        g.draw(new Line2D.Double(x(from) + sideX, y(from) + sideY, x(to) + sideX, y(to) + sideY));
    }

    private void drawStation(Graphics2D g, int station) {
        Shape circle = shapeOf(station);
        g.setColor(ScotlandYardArt.TAXI);
        g.fill(circle);
        if (!map.connections(station, Transport.BUS).isEmpty()) {
            Graphics2D lower = (Graphics2D) g.create();
            lower.clip(new Rectangle2D.Double(x(station) - RADIUS, y(station), 2 * RADIUS, RADIUS));
            lower.setColor(ScotlandYardArt.BUS);
            lower.fill(circle);
            lower.dispose();
        }
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(Color.BLACK);
        g.draw(circle);
        boolean underground = !map.connections(station, Transport.UNDERGROUND).isEmpty();
        Shape box = new Rectangle2D.Double(x(station) - RADIUS + 0.5, y(station) - 6, 2 * RADIUS - 1, 12);
        g.setColor(underground ? ScotlandYardArt.UNDERGROUND : Color.WHITE);
        g.fill(box);
        g.setColor(underground ? Color.WHITE : Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        ScotlandYardArt.drawCentred(g, String.valueOf(station), x(station), y(station));
    }
}
