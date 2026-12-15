package games.descent2e;

import core.AbstractGameData;
import core.components.*;
import core.properties.PropertyString;
import core.properties.PropertyStringArray;
import games.descent2e.actions.tokens.TokenAction;
import games.descent2e.components.*;
import games.descent2e.components.cards.RelicCard;
import games.descent2e.components.cards.SearchCard;
import games.descent2e.components.cards.ShopCard;
import games.descent2e.components.tokens.DToken;
import games.descent2e.components.tokens.Door;
import games.descent2e.concepts.DescentReward;
import games.descent2e.concepts.GameOverCondition;
import games.descent2e.concepts.Quest;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import utilities.Pair;
import utilities.Vector2D;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.*;

import static games.descent2e.DescentConstants.archetypeHash;

public class DescentGameData extends AbstractGameData {
    List<GridBoard> tiles;
    List<GraphBoard> boardConfigurations;
    List<Hero> heroes;
    List<Deck<Card>> decks;
    Deck<Card> searchCards;
    Deck<Card> act1ShopCards;
    Deck<Card> act2ShopCards;
    Deck<Card> relicCards;
    List<Quest> quests;
    List<Quest> sideQuests;
    HashMap<String, HashMap<String, Monster>> monsters;
    HashMap<String, HashMap<String, Monster>> lieutenants;

    @Override
    public void load(String dataPath) {
        tiles = GridBoard.loadBoards(dataPath + "tiles.json");
        boardConfigurations = GraphBoard.loadBoards(dataPath + "boards.json");

        DescentDice.loadDice(dataPath + "/components/dice.json");
        heroes = Hero.loadHeroes(dataPath + "heroes.json");
        monsters = loadMonsters(dataPath + "monsters.json");
        lieutenants = loadLieutenants(dataPath + "lieutenants.json");

        quests = loadQuests(dataPath + "mainQuestsOriginal.json");
//        sideQuests = loadQuests(dataPath + "sideQuests.json");

        searchCards = SearchCard.loadCards(dataPath + "searchCards.json");
        Pair<Deck<Card>, Deck<Card>> shopCards = ShopCard.loadCards(dataPath + "shopCards.json");
        act1ShopCards = shopCards.a;
        act2ShopCards = shopCards.b;
        relicCards = RelicCard.loadCards(dataPath + "relicCards.json");

        decks = new ArrayList<>();
        // Read all class decks
        File classesPath = new File(dataPath + "classes/");
        File[] filesList = classesPath.listFiles();
        if (filesList != null) {
            for (File f: filesList) {
                decks.addAll(Deck.loadDecksOfCards(f.getAbsolutePath()));
            }
        }
    }

    @Override
    public GridBoard findGridBoard(String name) {
        for (GridBoard gb: tiles) {
            if (gb.getComponentName().equalsIgnoreCase(name)) {
                return gb;
            }
        }
        return null;
    }

    @Override
    public GraphBoard findGraphBoard(String name) {
        for (GraphBoard gb: boardConfigurations) {
            if (gb.getComponentName().equalsIgnoreCase(name)) {
                return gb;
            }
        }
        return null;
    }

    @Override
    public Token findToken(String name) {
        for (Token t: heroes) {
            if (t.getComponentName().equalsIgnoreCase(name)) {
                return t;
            }
        }
        return null;
    }

    @Override
    public Deck<Card> findDeck(String name) {
        for (Deck<Card> d: decks) {
            if (name.equalsIgnoreCase(d.getComponentName())) {
                return d.copy();
            }
        }
        return null;
    }

    public Quest findQuest(String name) {
        for (Quest q: quests) {
            if (q.getName().equalsIgnoreCase(name)) {
                return q.copy();
            }
        }
        return null;
    }

    public Hero findHero(String name) {
        for (Hero h: heroes) {
            if (h.getComponentName().equalsIgnoreCase(name)) {
                return h.copy();
            }
        }
        throw new IllegalArgumentException("Hero not found: " + name);
    }

    public List<Hero> findHeroes(DescentTypes.Archetype archetype) {
        List<Hero> heroes = new ArrayList<>();
        for (Hero f: this.heroes) {
            if (f.getTokenType().equalsIgnoreCase("hero")) {
                String arch = ((PropertyString)f.getProperty(archetypeHash)).value;
                if (arch != null && arch.equalsIgnoreCase(archetype.name())) {
                    heroes.add(f.copy());
                }
            }
        }
        return heroes;
    }

    public HashMap<String, Monster> findMonster(String name) {
        return monsters.get(name);
    }
    public HashMap<String, Monster> findLieutenant(String name) {
        return lieutenants.get(name);
    }

    public List<Pair<String, HashMap<String, Monster>>> findMonstersWithTrait(String trait) {
        List<Pair<String, HashMap<String, Monster>>> possible = new ArrayList<>();
        for (int i = 0; i < monsters.values().size(); i++) {
            String name = monsters.keySet().toArray()[i].toString();
            Monster monster = ((Monster) ((HashMap) monsters.values().toArray()[i]).values().toArray()[0]);
            String[] traits = ((PropertyStringArray) monster.getProperty("traits")).getValues();
            if (trait.contains("All") || Arrays.asList(traits).contains(trait))
                possible.add(new Pair<>(name, monsters.get(name)));
        }
        return possible;
    }

    private static ArrayList<Quest> loadQuests(String dataPath) {

        JSONParser jsonParser = new JSONParser();
        ArrayList<Quest> quests = new ArrayList<>();

        try (FileReader reader = new FileReader(dataPath)) {
            JSONArray data = (JSONArray) jsonParser.parse(reader);

            for (Object o : data) {
                JSONObject obj = (JSONObject) o;
                Quest q = new Quest();
                q.setName((String) obj.get("id"));

                // Find act
                int act = 1;
                Object actObj = obj.get("act");
                if (actObj != null) {
                    act = (int) (long) actObj;
                }
                q.setAct(act);

                // Find expected XP for the Quest
                int xp = 0;
                Object xpObj = obj.get("starting-xp");
                if (xpObj != null) {
                    xp = (int) (long) xpObj;
                }
                q.setStartingXP(xp);

                // Find expected Gold for the Quest
                int gold = 0;
                Object goldObj = obj.get("starting-gold");
                if (goldObj != null) {
                    gold = (int) (long) goldObj;
                }
                q.setGold(gold);

                // Find all boards for the quest
                ArrayList<String> boards = new ArrayList<>();
                JSONArray bs = (JSONArray) obj.get("boards");
                if (bs != null) {
                    for (Object o2 : bs) {
                        boards.add((String) o2);
                    }
                    q.setBoards(boards);
                }

                // Find starting locations for players, maps to a board
                Map<String, List<Vector2D>> startingLocations = new HashMap<>();
                JSONArray ls = (JSONArray) obj.get("starting-locations");
                if (ls != null) {
                    int i = 0;
                    for (Object b: ls) {
                        JSONArray board = (JSONArray) b;
                        ArrayList<Vector2D> locations = new ArrayList<>();
                        for (Object o2: board) {
                            JSONArray arr = (JSONArray) o2;
                            locations.add(new Vector2D((int)(long)arr.get(0), (int)(long)arr.get(1)));
                        }
                        startingLocations.put(boards.get(i), locations);
                        i++;
                    }
                    q.setStartingLocations(startingLocations);
                }
                String lt = (String) obj.get("starting-tile");
                q.setStartingTile(lt);

                // Find random starting locations for Tokens, if defined
                JSONArray rts = (JSONArray) obj.get("random-tokens");
                ArrayList<String> rtPos = new ArrayList<>();
                if (rts != null) {
                    for (Object b : rts) {
                        rtPos.add((String) b);
                    }
                    q.setRandomLocations(rtPos);
                }

                // Find monsters traits for open groups
                ArrayList<String> qTraits = new ArrayList<>();

                JSONArray mts = (JSONArray) obj.get("traits");
                if (mts != null) {
                    for (Object o1 : mts) {
                        qTraits.add((String) o1);
                    }
                    q.setMonsterTraits(qTraits);
                }

                // Find monsters
                ArrayList<String[]> qMonsters = new ArrayList<>();

                JSONArray ms = (JSONArray) obj.get("monsters");
                if (ms != null) {
                    for (Object o1 : ms) {
                        JSONArray mDef = (JSONArray) o1;
                        qMonsters.add((String[]) mDef.toArray(new String[0]));
                    }
                    q.setMonsters(qMonsters);
                }

                // Find tokens
                ArrayList<DToken.DTokenDef> qTokens = new ArrayList<>();
                JSONArray ts = (JSONArray) obj.get("tokens");
                if (ts != null) {
                    List<String[]> figures = new ArrayList<>();
                    for (Object o1 : ts) {
                        JSONArray tDef = (JSONArray) o1;
                        DToken.DTokenDef def = new DToken.DTokenDef();
                        def.setTokenType(DescentTypes.DescentToken.valueOf((String) tDef.get(0)));
                        def.setAltName((String) tDef.get(1));
                        def.setSetupHowMany((String) tDef.get(2));
                        def.setLocations(jsonArrayToStringArray((JSONArray) tDef.get(3)));

                        String[] rules = ((String) tDef.get(4)).split(";");
                        ArrayList<TokenAction> effects = new ArrayList<>();
                        HashMap<Figure.Attribute, Integer> attributeModifiers = new HashMap<>();
                        for (String rule: rules) {
                            if (rule.contains("AttributeModifier")) {
                                // An attribute modifier
                                String[] split = rule.split(":");
                                attributeModifiers.put(Figure.Attribute.valueOf(split[1]), Integer.parseInt(split[2]));
                            } else if (rule.contains("Effect")) {
                                // An effect, needs a no-arg constructor
                                try {
                                    String location = rule.contains("Skill") ? "archetypeskills." : "tokens.";
                                    Class<?> clazz = Class.forName("games.descent2e.actions." + location + rule.split(":")[1]);
                                    TokenAction effect = (TokenAction) clazz.getDeclaredConstructor().newInstance();
                                    effects.add(effect);
                                } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
                                    e.printStackTrace();
                                }
                            } else if (rule.contains("Figure")) {
                                // Create an additional Figure based on the rules
                                String[] split = rule.split(":");
                                String count = split[1].split("-")[1];
                                String name = split[2].split("-")[1];
                                String actions = split[3].split("-")[1];
                                String hp = split[4].split("-")[1];
                                String fatigue = split[5].split("-")[1];
                                String[] figure = { name, count, actions, hp, fatigue, String.join(",", def.getLocations()) };
                                figures.add(figure);
                            }
                        }
                        def.setEffects(effects);
                        def.setAttributeModifiers(attributeModifiers);
                        qTokens.add(def);
                    }
                    q.setTokens(qTokens);
                    if (!figures.isEmpty())
                        q.setOtherFigures(figures);
                }

                // Find doors
                ArrayList<String[]> qDoors = new ArrayList<>();
                JSONArray ds = (JSONArray) obj.get("doors");
                if (ds != null) {
                    for (Object o1 : ds) {
                        JSONArray dDef = (JSONArray) o1;
                        qDoors.add((String[]) dDef.toArray(new String[0]));
                    }
                    q.setDoors(qDoors);
                }

                // Find special rules
                ArrayList<String[]> qRules = new ArrayList<>();

                JSONArray rules = (JSONArray) obj.get("rules");
                if (rules != null) {
                    for (Object o1 : rules) {
                        JSONArray rDef = (JSONArray) o1;
                        qRules.add((String[]) rDef.toArray(new String[0]));
                    }
                    q.setRules(qRules);
                }

                // Find game over conditions
                JSONArray gos = (JSONArray) obj.get("game-over");
                ArrayList<GameOverCondition> conditions = new ArrayList<>();
                if (gos != null) {
                    for (Object o1 : gos) {
                        JSONObject def = (JSONObject) o1;
                        String conditionClass = (String) def.get("id");
                        try {
                            // Create instance of class based on name
                            Class<?> clazz = Class.forName("games.descent2e.concepts." + conditionClass);
                            GameOverCondition condition = (GameOverCondition) clazz.getDeclaredConstructor().newInstance();
                            condition.parse(def);  // Fill in details
                            conditions.add(condition);  // Add to list
                        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
                            e.printStackTrace();
                        }
                    }
                }
                q.setGameOverConditions(conditions);

                // Find rewards
                JSONArray crs = (JSONArray) obj.get("common-rewards");
                ArrayList<DescentReward> commonRewards = new ArrayList<>();
                if (crs != null) {
                    for (Object o1 : crs) {
                        commonRewards.add(DescentReward.parse((JSONObject) o1));
                    }
                }
                q.setCommonRewards(commonRewards);
                JSONArray hrs = (JSONArray) obj.get("hero-rewards");
                ArrayList<DescentReward> heroRewards = new ArrayList<>();
                if (hrs != null) {
                    for (Object o1 : hrs) {
                        commonRewards.add(DescentReward.parse((JSONObject) o1));
                    }
                }
                q.setHeroRewards(heroRewards);
                JSONArray ors = (JSONArray) obj.get("overlord-rewards");
                ArrayList<DescentReward> overlordRewards = new ArrayList<>();
                if (ors != null) {
                    for (Object o1 : ors) {
                        commonRewards.add(DescentReward.parse((JSONObject) o1));
                    }
                }
                q.setOverlordRewards(overlordRewards);

                // Quest read complete
                quests.add(q);
            }

        } catch (IOException | ParseException e) {
            e.printStackTrace();
        }

        return quests;
    }

    private static String[] jsonArrayToStringArray(JSONArray ar) {
        String[] ar2 = new String[ar.size()];
        for (int i = 0; i < ar.size(); i++) {
            ar2[i] = (String) ar.get(i);
        }
        return ar2;
    }

    private static HashMap<String, HashMap<String, Monster>> loadMonsters(String dataPath) {
        HashMap<String, HashMap<String, Monster>> monsters = new HashMap<>();

        JSONParser jsonParser = new JSONParser();
        try (FileReader reader = new FileReader(dataPath)) {
            JSONArray data = (JSONArray) jsonParser.parse(reader);

            for (Object o : data) {
                JSONObject obj = (JSONObject) o;

                String key = (String) obj.get("id");
                Monster superT = new Monster();
                HashSet<String> ignoreKeys = new HashSet<String>(){{
                    add("act1");
                    add("act2");
                    add("id");
                }};

                superT.loadFigure(obj, ignoreKeys);

                ignoreKeys.clear();
                ignoreKeys.add("type");
                ignoreKeys.add("id");

                HashMap<String, Monster> monsterDef = new HashMap<>();
                Monster act1m = new Monster();
                act1m.loadFigure((JSONObject) ((JSONArray)obj.get("act1")).get(0), ignoreKeys);
                Monster act1M = new Monster();
                act1M.loadFigure((JSONObject) ((JSONArray)obj.get("act1")).get(1), ignoreKeys);

                Monster act2m = new Monster();
                act2m.loadFigure((JSONObject) ((JSONArray)obj.get("act2")).get(0), ignoreKeys);
                Monster act2M = new Monster();
                act2M.loadFigure((JSONObject) ((JSONArray)obj.get("act2")).get(1), ignoreKeys);

                String attackType = ((JSONArray)obj.get("attackType")).get(1).toString();
                //System.out.println(attackType);
                act1m.setAttackType(attackType);
                act1M.setAttackType(attackType);
                act2m.setAttackType(attackType);
                act2M.setAttackType(attackType);
                superT.setAttackType(attackType);

                monsterDef.put("1-minion", act1m);
                monsterDef.put("1-master", act1M);
                monsterDef.put("2-minion", act2m);
                monsterDef.put("2-master", act2M);
                monsterDef.put("super", superT);

                monsters.put(key, monsterDef);
            }
        } catch (IOException | ParseException e) {
            e.printStackTrace();
        }

        return monsters;
    }

    private static HashMap<String, HashMap<String, Monster>> loadLieutenants(String dataPath) {
        HashMap<String, HashMap<String, Monster>> monsters = new HashMap<>();

        JSONParser jsonParser = new JSONParser();
        try (FileReader reader = new FileReader(dataPath)) {
            JSONArray data = (JSONArray) jsonParser.parse(reader);

            for (Object o : data) {
                JSONObject obj = (JSONObject) o;

                String key = (String) obj.get("id");
                Monster superT = new Monster();
                superT.setLieutenant(true);
                HashSet<String> ignoreKeys = new HashSet<String>(){{
                    add("act1");
                    add("act2");
                    add("id");
                }};

                superT.loadFigure(obj, ignoreKeys);

                String attackType = ((JSONArray)obj.get("attackType")).get(1).toString();
                superT.setAttackType(attackType);

                ignoreKeys.clear();
                ignoreKeys.add("type");
                ignoreKeys.add("id");

                HashMap<String, Monster> monsterDef = new HashMap<>();
                Monster act1two = superT.copy();
                act1two.loadFigure((JSONObject) ((JSONArray)obj.get("act1")).get(0), ignoreKeys);
                Monster act1three = superT.copy();
                act1three.loadFigure((JSONObject) ((JSONArray)obj.get("act1")).get(1), ignoreKeys);
                Monster act1four = superT.copy();
                act1four.loadFigure((JSONObject) ((JSONArray)obj.get("act1")).get(2), ignoreKeys);

                Monster act2two = superT.copy();
                act2two.loadFigure((JSONObject) ((JSONArray)obj.get("act2")).get(0), ignoreKeys);
                Monster act2three = superT.copy();
                act2three.loadFigure((JSONObject) ((JSONArray)obj.get("act2")).get(1), ignoreKeys);
                Monster act2four = superT.copy();
                act2four.loadFigure((JSONObject) ((JSONArray)obj.get("act2")).get(2), ignoreKeys);

                monsterDef.put("1-2", act1two);
                monsterDef.put("1-3", act1three);
                monsterDef.put("1-4", act1four);
                monsterDef.put("2-2", act2two);
                monsterDef.put("2-3", act2three);
                monsterDef.put("2-4", act2four);
                monsterDef.put("super", superT);

                monsters.put(key, monsterDef);
            }
        } catch (IOException | ParseException e) {
            e.printStackTrace();
        }

        return monsters;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DescentGameData that = (DescentGameData) o;
        return Objects.equals(tiles, that.tiles) && Objects.equals(boardConfigurations, that.boardConfigurations) &&
                Objects.equals(heroes, that.heroes) && Objects.equals(decks, that.decks) &&
                Objects.equals(searchCards, that.searchCards) && Objects.equals(quests, that.quests) &&
                Objects.equals(act1ShopCards, that.act1ShopCards) && Objects.equals(act2ShopCards, that.act2ShopCards) &&
                Objects.equals(relicCards, that.relicCards) && Objects.equals(sideQuests, that.sideQuests) &&
                Objects.equals(monsters, that.monsters) && Objects.equals(lieutenants, that.lieutenants);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tiles, boardConfigurations, heroes, decks, searchCards, act1ShopCards, act2ShopCards, relicCards, quests, sideQuests, monsters, lieutenants);
    }

    public DescentGameData copy() {
        DescentGameData copy = new DescentGameData();
        copy.tiles = new ArrayList<>();
        for (GridBoard gb: tiles) {
            copy.tiles.add(gb.copy());
        }
        copy.boardConfigurations = new ArrayList<>();
        for (GraphBoard gb: boardConfigurations) {
            copy.boardConfigurations.add(gb.copy());
        }
        copy.heroes = new ArrayList<>();
        for (Hero h: heroes) {
            copy.heroes.add(h.copy());
        }
        copy.decks = new ArrayList<>();
        for (Deck<Card> d: decks) {
            copy.decks.add(d.copy());
        }
        copy.searchCards = searchCards.copy();
        copy.act1ShopCards = act1ShopCards.copy();
        copy.act2ShopCards = act2ShopCards.copy();
        copy.relicCards = relicCards.copy();
        copy.quests = new ArrayList<>();
        for (Quest q: quests) {
            copy.quests.add(q.copy());
        }
        if (sideQuests != null) {
            copy.sideQuests = new ArrayList<>();
            for (Quest q : sideQuests) {
                copy.sideQuests.add(q.copy());
            }
        }
        copy.monsters = new HashMap<>();
        for (String k: monsters.keySet()) {
            HashMap<String, Monster> monsterDef = new HashMap<>();
            for (String k2: monsters.get(k).keySet()) {
                monsterDef.put(k2, monsters.get(k).get(k2).copy());
            }
            copy.monsters.put(k, monsterDef);
        }
        copy.lieutenants = new HashMap<>();
        for (String k: lieutenants.keySet()) {
            HashMap<String, Monster> monsterDef = new HashMap<>();
            for (String k2: lieutenants.get(k).keySet()) {
                monsterDef.put(k2, lieutenants.get(k).get(k2).copy());
            }
            copy.lieutenants.put(k, monsterDef);
        }
        return copy;
    }

    public List<GridBoard> getTiles() {
        return tiles;
    }
    public List<GraphBoard> getBoardConfigurations() {
        return boardConfigurations;
    }
    public List<Quest> getQuests() {
        return quests;
    }
    public HashMap<String, HashMap<String, Monster>> getMonsters() {
        return monsters;
    }
    public HashMap<String, HashMap<String, Monster>> getLieutenants() {
        return lieutenants;
    }
}
