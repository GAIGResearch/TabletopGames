package games.renaissance.gui;

import evaluation.optimisation.TunableParameters;
import games.renaissance.RenaissanceParameters;
import games.renaissance.RenaissanceUtils;
import games.renaissance.components.Material;
import games.renaissance.components.PatronCard;
import games.renaissance.components.RenaissanceTheme;
import games.renaissance.components.WorkshopCard;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static games.renaissance.RenaissanceParameters.N_TIERS;

public final class RenaissanceCardGraphics {
    public static final int WIDTH = 360, HEIGHT = 500;
    private static final Color INK = new Color(40, 39, 51);

    private RenaissanceCardGraphics() {
    }

    public static BufferedImage workshop(WorkshopCard card, RenaissanceParameters params, BufferedImage artwork) {
        RenaissanceTheme theme = params.theme;
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        prepare(g, theme, card.guild);
        header(g, theme.title, theme.tier(card.tier), card.getComponentName());
        illustration(g, theme, card.guild, artwork);
        g.setColor(INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        g.drawString("PRESTIGE", 28, 310);
        g.drawString("DISCOUNT", 190, 310);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 35));
        g.drawString(Integer.toString(card.prestige), 28, 350);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.drawString("-" + card.discount + " " + theme.material(card.guild), 190, 345);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString("COST", 28, 384);
        for (Material material : Material.values()) {
            int x = 28 + material.ordinal() * 62;
            g.setColor(new Color(theme.colour(material)));
            g.fillRoundRect(x, 398, 54, 55, 12, 12);
            g.setColor(INK);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            center(g, theme.abbreviation(material), x + 27, 418);
            center(g, Integer.toString(card.getCost(material)), x + 27, 440);
        }
        footer(g, "Catalogue " + card.catalogueId);
        g.dispose();
        return image;
    }

    public static BufferedImage patron(PatronCard card, RenaissanceParameters params, BufferedImage artwork) {
        RenaissanceTheme theme = params.theme;
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        prepare(g, theme, card.focus);
        header(g, theme.title, "PATRONAGE", card.getComponentName());
        illustration(g, theme, card.focus, artwork);
        g.setColor(INK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 30));
        center(g, params.patronPrestige + " prestige", WIDTH / 2, 327);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        center(g, params.patronRequiredWorkshops + " " + theme.workshop + "s", WIDTH / 2, 373);
        center(g, params.patronRequiredGuilds + " " + theme.guild + "s", WIDTH / 2, 403);
        center(g, params.patronFocusWorkshops + " " + theme.material(card.focus) + " cards", WIDTH / 2, 433);
        footer(g, params.petitions() ? "Attracted by petition" : "Attracted automatically");
        g.dispose();
        return image;
    }

    private static void prepare(Graphics2D g, RenaissanceTheme theme, Material material) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(theme.colour(material)));
        g.fillRoundRect(0, 0, WIDTH, HEIGHT, 24, 24);
        g.setColor(new Color(theme.paper));
        g.fillRoundRect(10, 10, WIDTH - 20, HEIGHT - 20, 18, 18);
        g.setColor(INK);
    }

    private static void header(Graphics2D g, String title, String tier, String name) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        center(g, title.toUpperCase(Locale.ROOT), WIDTH / 2, 37);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 25));
        center(g, name, WIDTH / 2, 71);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        center(g, tier.toUpperCase(Locale.ROOT), WIDTH / 2, 95);
    }

    private static void illustration(Graphics2D g, RenaissanceTheme theme, Material material, BufferedImage artwork) {
        Shape clip = g.getClip();
        g.clip(new RoundRectangle2D.Double(28, 112, 304, 174, 16, 16));
        if (artwork != null) {
            double scale = Math.max(304.0 / artwork.getWidth(), 174.0 / artwork.getHeight());
            int w = (int) Math.ceil(artwork.getWidth() * scale), h = (int) Math.ceil(artwork.getHeight() * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(artwork, (WIDTH - w) / 2, 199 - h / 2, w, h, null);
        } else {
            g.setColor(new Color(theme.colour(material)));
            g.fillRect(28, 112, 304, 174);
            g.setColor(new Color(255, 255, 255, 55));
            for (int i = 0; i < 8; i++) {
                g.drawOval(20 + i * 17, 38 + i * 10, 320 - i * 34, 320 - i * 20);
            }
            g.drawImage(emblem(theme, material, 126), 117, 136, null);
        }
        g.setClip(clip);
    }

    private static BufferedImage emblem(RenaissanceTheme theme, Material material, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.scale(size / 100.0, size / 100.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(theme.paper));
        g.fillOval(2, 2, 96, 96);
        g.setColor(new Color(theme.colour(material)).darker());
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (theme) {
            case RENAISSANCE -> {
                g.fillPolygon(new int[]{15, 50, 85}, new int[]{35, 17, 35}, 3);
                for (int x = 25; x <= 75; x += 25) g.fillRect(x - 4, 40, 8, 30);
                g.fillRect(17, 72, 66, 8);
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

    static String artName(WorkshopCard card) {
        return Integer.toString(card.catalogueId);
    }

    static String artName(PatronCard card) {
        return "patron-" + card.focus.name();
    }

    /**
     * Returns null if the directory is null, or has no illustration with this name.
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
     * Writes an image of every card. See data/renaissance/README.md.
     *
     * @param args the output directory, then optionally a JSON file of game parameters and a directory of illustrations
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 3) throw new IllegalArgumentException(
                "Usage: RenaissanceCardGraphics output-directory [game-parameters.json] [art-directory]");
        RenaissanceParameters params = new RenaissanceParameters();
        if (args.length >= 2) TunableParameters.loadFromJSONFile(params, args[1]);
        Path output = Path.of(args[0]);
        Path art = args.length == 3 ? Path.of(args[2]) : null;
        Files.createDirectories(output);
        for (int tier = 1; tier <= N_TIERS; tier++) {
            for (WorkshopCard card : RenaissanceUtils.createWorkshops(params, tier)) {
                String name = artName(card);
                ImageIO.write(workshop(card, params, readArt(art, name)), "png", output.resolve(name + ".png").toFile());
            }
        }
        // any material may be the focus of a patron in a game
        for (Material material : Material.values()) {
            PatronCard card = new PatronCard(material, params.theme);
            String name = artName(card);
            ImageIO.write(patron(card, params, readArt(art, name)), "png", output.resolve(name + ".png").toFile());
        }
    }
}
