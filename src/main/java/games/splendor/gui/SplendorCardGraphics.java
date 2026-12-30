package games.splendor.gui;

import evaluation.optimisation.TunableParameters;
import games.splendor.SplendorParameters;
import games.splendor.SplendorUtils;
import games.splendor.components.Gem;
import games.splendor.components.NobleCard;
import games.splendor.components.SplendorTheme;
import games.splendor.components.DevelopmentCard;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static games.splendor.SplendorParameters.N_LEVELS;

public final class SplendorCardGraphics {
    public static final int WIDTH = 360, HEIGHT = 500;
    private static final Color INK = new Color(40, 39, 51);

    private SplendorCardGraphics() {
    }

    public static BufferedImage card(DevelopmentCard card, SplendorParameters params, BufferedImage artwork) {
        SplendorTheme theme = params.theme;
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        prepare(g, theme, card.colour);
        header(g, theme.title, theme.level(card.level), card.getComponentName());
        illustration(g, theme, card.colour, artwork);
        g.setColor(INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        g.drawString("PRESTIGE", 28, 310);
        g.drawString("BONUS", 190, 310);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 35));
        g.drawString(Integer.toString(card.prestige), 28, 350);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.drawString("+" + card.bonus + " " + theme.gem(card.colour), 190, 345);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString("COST", 28, 384);
        for (Gem gem : Gem.values()) {
            int x = 28 + gem.ordinal() * 62;
            g.setColor(new Color(theme.rgb(gem)));
            g.fillRoundRect(x, 398, 54, 55, 12, 12);
            g.setColor(INK);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            center(g, theme.abbreviation(gem), x + 27, 418);
            center(g, Integer.toString(card.getCost(gem)), x + 27, 440);
        }
        footer(g, "Catalogue " + card.catalogueId);
        g.dispose();
        return image;
    }

    public static BufferedImage noble(NobleCard card, SplendorParameters params, BufferedImage artwork) {
        SplendorTheme theme = params.theme;
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        prepare(g, theme, mainColour(card));
        header(g, theme.title, theme.noble, card.getComponentName());
        illustration(g, theme, mainColour(card), artwork);
        g.setColor(INK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 30));
        center(g, params.noblePrestige + " prestige", WIDTH / 2, 327);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        int y = 367;
        if (card.minCards > 0) {
            center(g, card.minCards + " cards", WIDTH / 2, y);
            y += 28;
        }
        if (card.minColours > 0) {
            center(g, card.minColours + " " + theme.colour + "s", WIDTH / 2, y);
            y += 28;
        }
        for (Gem gem : Gem.values()) {
            if (card.getRequirement(gem) == 0) continue;
            center(g, card.getRequirement(gem) + " " + theme.gem(gem) + " cards", WIDTH / 2, y);
            y += 28;
        }
        footer(g, switch (params.nobleAcquisition) {
            case AS_ACTION -> "Attracted as an action";
            case CHOOSE_ONE -> "Attracted at the end of a turn, one at a time";
            case AUTOMATIC_ONE, AUTOMATIC_ALL -> "Attracted automatically at the end of a turn";
        });
        g.dispose();
        return image;
    }

    // the colour with the highest requirement (the first if there are several)
    private static Gem mainColour(NobleCard card) {
        return Stream.of(Gem.values())
                .max(Comparator.comparingInt(card::getRequirement).thenComparing(Comparator.reverseOrder())).orElseThrow();
    }

    private static void prepare(Graphics2D g, SplendorTheme theme, Gem gem) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(theme.rgb(gem)));
        g.fillRoundRect(0, 0, WIDTH, HEIGHT, 24, 24);
        g.setColor(new Color(theme.paper));
        g.fillRoundRect(10, 10, WIDTH - 20, HEIGHT - 20, 18, 18);
        g.setColor(INK);
    }

    private static void header(Graphics2D g, String title, String level, String name) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        center(g, title.toUpperCase(Locale.ROOT), WIDTH / 2, 37);
        int size = 25;
        do g.setFont(new Font(Font.SERIF, Font.BOLD, size--));
        while (size > 10 && g.getFontMetrics().stringWidth(name) > WIDTH - 40);
        center(g, name, WIDTH / 2, 71);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        center(g, level.toUpperCase(Locale.ROOT), WIDTH / 2, 95);
    }

    private static void illustration(Graphics2D g, SplendorTheme theme, Gem gem, BufferedImage artwork) {
        Shape clip = g.getClip();
        g.clip(new RoundRectangle2D.Double(28, 112, 304, 174, 16, 16));
        if (artwork != null) {
            double scale = Math.max(304.0 / artwork.getWidth(), 174.0 / artwork.getHeight());
            int w = (int) Math.ceil(artwork.getWidth() * scale), h = (int) Math.ceil(artwork.getHeight() * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(artwork, (WIDTH - w) / 2, 199 - h / 2, w, h, null);
        } else {
            g.setColor(new Color(theme.rgb(gem)));
            g.fillRect(28, 112, 304, 174);
            g.setColor(new Color(255, 255, 255, 55));
            for (int i = 0; i < 8; i++) {
                g.drawOval(20 + i * 17, 38 + i * 10, 320 - i * 34, 320 - i * 20);
            }
            g.drawImage(emblem(theme, gem, 126), 117, 136, null);
        }
        g.setClip(clip);
    }

    private static BufferedImage emblem(SplendorTheme theme, Gem gem, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.scale(size / 100.0, size / 100.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(theme.paper));
        g.fillOval(2, 2, 96, 96);
        g.setColor(new Color(theme.rgb(gem)).darker());
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (theme) {
            case SPLENDOR -> {
                // a cut gem
                g.fillPolygon(new int[]{30, 70, 86, 50, 14}, new int[]{24, 24, 42, 82, 42}, 5);
                g.setColor(new Color(theme.paper));
                g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(14, 42, 86, 42);
                g.drawPolyline(new int[]{30, 38, 50, 62, 70}, new int[]{24, 42, 24, 42, 24}, 5);
                g.drawPolyline(new int[]{38, 50, 62}, new int[]{42, 82, 42}, 3);
            }
            case BAKERY -> {
                g.fill(new Ellipse2D.Double(14, 34, 72, 39));
                g.setColor(new Color(theme.paper));
                for (int x = 32; x < 75; x += 16) g.drawLine(x, 42, x - 9, 55);
            }
            case TEXTILES -> {
                g.fillRoundRect(26, 21, 48, 58, 10, 10);
                g.setColor(new Color(theme.paper));
                for (int x = 34; x < 74; x += 10) g.drawLine(x, 27, x, 74);
                for (int y = 32; y < 78; y += 10) g.drawLine(30, y, 70, y);
            }
            case HORTICULTURE -> {
                g.fillPolygon(new int[]{30, 70, 63, 37}, new int[]{62, 62, 84, 84}, 4);
                g.drawLine(50, 61, 50, 23);
                g.fill(new Ellipse2D.Double(30, 22, 22, 15));
                g.fill(new Ellipse2D.Double(50, 35, 22, 15));
            }
        }
        g.dispose();
        return image;
    }

    private static void footer(Graphics2D g, String text) {
        g.setColor(INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        center(g, text, WIDTH / 2, 479);
    }

    private static void center(Graphics2D g, String text, int x, int baseline) {
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    static String artName(DevelopmentCard card) {
        return Integer.toString(card.catalogueId);
    }

    static String artName(NobleCard card) {
        return Stream.of(Gem.values()).filter(gem -> card.getRequirement(gem) > 0).map(Gem::name)
                .collect(Collectors.joining("-", "noble-", ""));
    }

    /**
     * The illustration with this name (or null if there is no directory, or it does not have one)
     */
    static BufferedImage readArt(Path directory, String name) throws IOException {
        if (directory == null) return null;
        Path file = directory.resolve(name + ".png");
        if (!Files.isRegularFile(file)) return null;
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) throw new IOException("Invalid image: " + file);
        return image;
    }

    /**
     * Writes an image of every card. See data/splendor/README.md.
     *
     * @param args the output directory, then optionally a JSON file of game parameters and a directory of illustrations
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 3) throw new IllegalArgumentException(
                "Usage: SplendorCardGraphics output-directory [game-parameters.json] [art-directory]");
        SplendorParameters params = new SplendorParameters();
        if (args.length >= 2) TunableParameters.loadFromJSONFile(params, args[1]);
        Path output = Path.of(args[0]);
        Path art = args.length == 3 ? Path.of(args[2]) : null;
        Files.createDirectories(output);
        for (int level = 1; level <= N_LEVELS; level++) {
            for (DevelopmentCard card : SplendorUtils.createCards(params, level)) {
                String name = artName(card);
                ImageIO.write(card(card, params, readArt(art, name)), "png", output.resolve(name + ".png").toFile());
            }
        }
        for (NobleCard card : SplendorUtils.createNobles(params)) {
            String name = artName(card);
            ImageIO.write(noble(card, params, readArt(art, name)), "png", output.resolve(name + ".png").toFile());
        }
    }
}
