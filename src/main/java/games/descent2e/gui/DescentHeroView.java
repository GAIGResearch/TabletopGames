package games.descent2e.gui;

import core.components.Card;
import core.components.Deck;
import core.properties.*;
import games.descent2e.DescentGameState;
import games.descent2e.DescentParameters;
import games.descent2e.DescentTypes;
import games.descent2e.components.Figure;
import games.descent2e.components.Hero;
import games.descent2e.components.DescentCard;
import games.descent2e.components.tokens.DToken;
import gui.views.ComponentView;
import utilities.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;

import static games.descent2e.gui.DescentGUI.foregroundColor;
import static gui.AbstractGUIManager.defaultItemSize;

public class DescentHeroView extends ComponentView {
    Hero hero;
    int heroIdx;
    DescentTypes.HeroClass heroClass;
    String imgPath;

    DescentGameState dgs;

    HashMap<Figure.Attribute, Vector2D> maxValuesPositionMap;
    HashMap<Figure.Attribute, Vector2D> valuesPositionMap;

    Image characterCard;
    static double characterCardScale;
    static Font descentFont, primaryAttributeF, secondaryAttributeF, labelFont, titleFont;

    HashMap<Rectangle, DescentCard> rectToCardMap;

    public DescentHeroView(DescentGameState dgs, Hero hero, int heroIdx, int width, int height) {
        super(hero, width, height);
        this.dgs = dgs;
        this.hero = hero;
        this.heroIdx = heroIdx;
        this.heroClass = Utils.searchEnum(DescentTypes.HeroClass.class, ((PropertyString) hero.getProperty("class")).value);
        this.imgPath = ((DescentParameters)dgs.getGameParameters()).dataPath + "/img/";

        rectToCardMap = new HashMap<>();

        maxValuesPositionMap = new HashMap<Figure.Attribute, Vector2D>() {{
            put(Figure.Attribute.MovePoints, new Vector2D(290, 122));
            put(Figure.Attribute.Health, new Vector2D(305, 212));
            put(Figure.Attribute.Fatigue, new Vector2D(315, 300));
            put(Figure.Attribute.Willpower, new Vector2D(65, 462));
            put(Figure.Attribute.Might, new Vector2D(85, 416));
            put(Figure.Attribute.Knowledge, new Vector2D(175, 416));
            put(Figure.Attribute.Awareness, new Vector2D(193, 462));
        }};

        String heroCard = imgPath + "heroes/" + hero.getName().toLowerCase().split("hero: ")[1].replace(" ", "-") + "-card.png";
        String archetypeCard = imgPath + "heroes/" + heroClass.getArchetype() + "-card.png";

        characterCard = ImageIO.GetInstance().getImage(heroCard);
        if (characterCard == null)
            characterCard = ImageIO.GetInstance().getImage(archetypeCard);

        characterCardScale = Math.max((width/2.) / characterCard.getWidth(null), 1.0 * height / characterCard.getHeight(null));

        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            descentFont = Font.createFont(Font.TRUETYPE_FONT, new File(((DescentParameters)dgs.getGameParameters()).dataPath + "fonts/VAFTHRUD.ttf"));
            ge.registerFont(descentFont);

            primaryAttributeF = new Font(descentFont.getName(), Font.BOLD, (int)(characterCardScale *45));
            secondaryAttributeF = new Font(descentFont.getName(), Font.BOLD, (int)(characterCardScale *30));
            labelFont = new Font("Arial", Font.BOLD, 10);

            titleFont = Font.createFont(Font.TRUETYPE_FONT, new File(((DescentParameters)dgs.getGameParameters()).dataPath + "fonts/Windlass.ttf"));
            ge.registerFont(titleFont);
            titleFont = new Font("Arial", Font.BOLD, (int)(characterCardScale *18));
        } catch (IOException | FontFormatException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void paintComponent(Graphics g1) {
        /* draw blank character card and fill in information */
        Graphics2D g = (Graphics2D) g1;

        // Draw character card
        int heroCardWidth = (int)(characterCardScale * characterCard.getWidth(null));
        int heroCardHeight = (int)(characterCardScale * characterCard.getHeight(null));
        g.drawImage(characterCard, 0, 0, heroCardWidth, heroCardHeight, null);

        Font f = g.getFont();

        // Draw name
        g.setColor(Color.black);
        g.setFont(titleFont);
        g.drawString(hero.getComponentName().split(":")[1].trim(), (int)(characterCardScale*20), (int)(characterCardScale*40));

        // Draw max attribute values
        g.setColor(foregroundColor);
        for (Figure.Attribute a: maxValuesPositionMap.keySet()) {
            if (a.isSecondary()) g.setFont(secondaryAttributeF);
            else g.setFont(primaryAttributeF);
            Vector2D where = maxValuesPositionMap.get(a);
            g.drawString("" + hero.getAttributeMax(a), (int)(where.getX() * characterCardScale), (int)(where.getY() * characterCardScale));
        }
        g.setFont(f);

        // Draw defence dice
        int diceCount = hero.getDefenceDice().getComponents().size();
        for (int i = 0; i < diceCount; i++) {
            Image toDraw = ImageIO.GetInstance().getImage(imgPath + "dice/" +hero.getDefenceDice().getDice(i).getColour().name().toLowerCase() + ".png");
            g.drawImage(toDraw, (int)((characterCardScale*285)+((i + (double)(1-diceCount)/2)*((double) defaultItemSize/6))), (int)(characterCardScale*353), defaultItemSize/3, defaultItemSize/3, null);
        }

        // Character ability
        GUIUtils.drawStringCentered(g, hero.getAbilityStr(), new Rectangle((int)(characterCardScale*370), (int)(characterCardScale*60), (int)(characterCardScale*230), (int)(characterCardScale*190)), Color.black, 12, true);

        // Draw character heroic feat on card (indicate if executed)
        GUIUtils.drawStringCentered(g, hero.getHeroicFeatStr(), new Rectangle((int)(characterCardScale*370), (int)(characterCardScale*280), (int)(characterCardScale*230),
                (int)(characterCardScale*210)), hero.isFeatAvailable() ? Color.black : Color.lightGray, 12, true);
        if (!hero.isFeatAvailable()) {
            GUIUtils.drawStringCentered(g, "Executed", new Rectangle((int)(characterCardScale*370), (int)(characterCardScale*380), (int)(characterCardScale*230),
                    (int)(characterCardScale*210)), Color.black, 16, true);
        }

        /* Draw other data stored on the figure */

        // Draw attribute current values
        g.setColor(foregroundColor);
        int n = 0;
        for (Figure.Attribute a: Figure.Attribute.values()) {
            if (!a.isSecondary()) {
                g.drawString(a.name() + " : " + hero.getAttributeValue(a), 5 + width/2, 15 + 15 * (n++));
            }
        }

        // Draw conditions
        g.drawString("Conditions:", 5 + width/2, 15 + 15 * (n++));
        if (hero.getConditions().isEmpty()) {
            g.drawString("None", 5 + width/2, 15 + 15 * (n++));
        }
        else {
            for (DescentTypes.DescentCondition c : hero.getConditions()) {
                g.drawString(c.name(), 5 + width/2, 15 + 15 * (n++));
            }
        }

        // Draw tokens player owns
        g.drawString("Tokens:",5 + width/2, 15 + 15 * (n++));
        boolean noToken = true;
        for (DToken t: dgs.getTokens()) {
            //System.out.println(t.getComponentName() + " ID: " + t.getOwnerId());
            if (t.getOwnerId() == hero.getComponentID()) {
                noToken = false;
                g.drawString(t.getComponentName(),5 + width/2, 15 + 15 * (n++));
            }
        }
        if (noToken) {
            g.drawString("None",5 + width/2, 15 + 15 * (n++));
        }

        /* Draw cards: skills, equipment, others */
        int cardHeight = (int)(heroCardHeight * 0.5);
        int cardWidth = (int)(heroCardWidth * 0.39);
        Pair<Integer, Integer> xy = new Pair<>(0, heroCardHeight + 5);
        xy = drawDeckOfCards(g, hero.getHandEquipment(), xy.a, xy.b, cardWidth, cardHeight);
        Card armor = hero.getArmor();
        if (armor != null) {
            drawCard(g, hero.getArmor(), xy.a, xy.b, cardWidth, cardHeight);
            rectToCardMap.put(new Rectangle(xy.a, xy.b, cardWidth, cardHeight), hero.getArmor());
            xy.a += cardWidth + 2;
            if (xy.a + cardWidth + 5 >= width) {
                xy.a = 0;
                xy.b += cardHeight + 2;
            }
        }
        drawDeckOfCards(g, hero.getOtherEquipment(), xy.a, xy.b, cardWidth, cardHeight);
        drawDeckOfCards(g, hero.getInventory(), xy.a, xy.b, cardWidth, cardHeight);
        drawDeckOfCards(g, hero.getSkills(), xy.a, xy.b, cardWidth, cardHeight);
    }

    private Pair<Integer, Integer> drawDeckOfCards(Graphics2D g, Deck<DescentCard> deck, int x, int y, int cardWidth, int cardHeight) {
        for (DescentCard card: deck.getComponents()) {
            drawCard(g, card, x, y, cardWidth, cardHeight);
            rectToCardMap.put(new Rectangle(x, y, cardWidth, cardHeight), card);
            x += cardWidth + 2;
            if (x + cardWidth + 50 >= width) {
                x = 0;
                y += cardHeight + 2;
            }
        }
        return new Pair<>(x, y);
    }

    public void drawCard(Graphics2D g, DescentCard card, int x, int y, int width, int height) {
        g.setColor(Color.darkGray);
        g.fillRoundRect(x, y, width, height, 5, 5);
        g.setColor(Color.white);

        Font f = g.getFont();
        g.setFont(f.deriveFont(f.getSize() * 0.6f));

        FontMetrics fm = g.getFontMetrics();
        int h = fm.getHeight();
        Property nameProp = card.getProperty("name");
        String name = nameProp.toString();
        y += h;
        g.drawString(name, x + width/2 - fm.stringWidth(name)/2, y);

        String text = "";

        Property XP = card.getProperty("XP");
        Property fatigue = card.getProperty("fatigue");
        if (XP != null || fatigue != null) {
            y += h;
            if (XP != null) {
                text = "XP: " + XP;
                if (fatigue != null) {
                    text += "; Fatigue: " + fatigue;
                }
            }
            else {
                text = "Fatigue: " + fatigue;
            }
            g.drawString(text, x + width / 2 - fm.stringWidth(text) / 2, y);
        }

        Property equipmentType = card.getProperty("equipmentType");
        if (equipmentType != null) {
            y += h;
            text = "Type: " + equipmentType;
            g.drawString(text, x + width / 2 - fm.stringWidth(text) / 2, y);
        }
        Property equipSlots = card.getProperty("equipSlots");
        if (equipmentType != null) {
            y += h;
            String[] slots = ((PropertyStringArray)equipSlots).getValues();
            text = Arrays.toString(slots);
            g.drawString(text, x + width / 2 - fm.stringWidth(text) / 2, y);
        }
        Property cost = card.getProperty("cost");
        if (equipmentType != null) {
            int w = fm.stringWidth(text);
            if (((PropertyInt) cost).value > 0)
                text = " " + cost + "G";
            else
                text = " [RELIC]";
            g.drawString(text, x + w / 2 + width / 2, y);
        }

        Property exhaust = card.getProperty("exhaust");
        if (exhaust != null) {
            boolean ex = ((PropertyBoolean)card.getProperty("exhaust")).value;
            if (ex) {
                y += h;
                text = "Exhausts On Use";
                g.drawString(text, x + width / 2 - fm.stringWidth(text) / 2, y);
            }
        }

        Property attackType = card.getProperty("attackType");
        if (attackType != null) {
            y += h;
            text = "Attack: " + attackType;
            g.drawString(text, x + width / 2 - fm.stringWidth(text) / 2, y);
        }

        Property attackPower = card.getProperty("attackPower");
        if (attackPower != null) {
            y += h;
            int idx = 0;
            int pad = 2;
            int startX = x + width/2 - hero.getAttackDice().getComponents().size() * (h+pad) / 2;
            String[] colors = ((PropertyStringArray)attackPower).getValues();
            for (String col: colors) {
                Image toDraw = ImageIO.GetInstance().getImage(imgPath + "dice/" + col + ".png");
                g.drawImage(toDraw, startX + idx*(h+pad), y-h*2/3, h, h,null);
                idx++;
            }
        }

        Property weaponSurges = card.getProperty("weaponSurges");
        if (weaponSurges != null) {
            int pad = 5;
            y += pad;
            String[] surges = ((PropertyStringArray)weaponSurges).getValues();
            for (String surge: surges) {
                y += h;
                Image toDraw = ImageIO.GetInstance().getImage(imgPath + "tokens/Surge_L.png");
                int startX = x + width/2 - (h + pad + fm.stringWidth(surge)) / 2;
                g.drawImage(toDraw, startX, y-h*2/3, h, h,null);
                g.drawString(surge.replace("_", " "), startX + h + pad, y);
            }
        }

        g.setFont(f);

        // Action and passive text are put as tooltips to not crowd view, below.

    }

    @Override
    public String getToolTipText(MouseEvent event) {
        Point p = new Point(event.getX(), event.getY());
        for (Rectangle r: rectToCardMap.keySet()) {
            if (r.contains(p)) {
                String toolTip = "";

                Property action = rectToCardMap.get(r).getProperty("action");
                if (action != null) {
                    toolTip += action;
                }
                Property passive = rectToCardMap.get(r).getProperty("passive");
                if (passive != null) {
                    if (action != null) toolTip += " ";
                    toolTip += passive;
                }

                if (toolTip.contains(";Effect:"))
                    toolTip = toolTip.split(";Effect:")[0];

                return toolTip;
            }
        }
        return super.getToolTipText(event);
    }
}
