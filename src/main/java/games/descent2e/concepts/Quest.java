package games.descent2e.concepts;

import games.descent2e.components.tokens.DToken;
import games.descent2e.components.tokens.Door;
import utilities.Vector2D;

import java.util.*;

// TODO: figure out how this works
public class Quest {

    private String name;
    private List<String> monsterTraits; // categories for randomly choosing which open groups to spawn
    private List<String[]> monsters;  // name, tile, bonus effects for each monster type
    private List<String[]> otherFigures; // name, corresponding token, attribute stats
    private List<DToken.DTokenDef> tokens;  // token, meaning, how many, where
    private List<String[]> doors; // doors, positions, open/closed/unlocked
    private List<String[]> rules; // reinforcements, fatigue increases/decreases, when, how much, where
    private List<GameOverCondition> gameOverConditions;  // How does the game end?
//    private ArrayList<DescentRule> rules;  // define these in code
//    private int heroWinsMinSatisfied;
//    private int overlordWinsMinSatisfied;
    private List<DescentReward> overlordRewards;
    private List<DescentReward> heroRewards;
    private List<DescentReward> commonRewards;
    private List<String> boards;
    private Map<String, List<Vector2D>> startingLocations;
    private String startingTile;
    private List<String> randomLocations;
    private List<Quest> nextMainQuests;
    private List<Quest> nextSideQuests;
    private int act;
    private int startingXP;
    private int gold;

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public List<String> getBoards() {
        return boards;
    }
    public void setBoards(List<String> boards) {
        this.boards = boards;
    }
    public List<Quest> getNextMainQuests() {
        return nextMainQuests;
    }
    public void setNextMainQuests(List<Quest> nextMainQuests) {
        this.nextMainQuests = nextMainQuests;
    }
    public List<Quest> getNextSideQuests() {
        return nextSideQuests;
    }
    public void setNextSideQuests(List<Quest> nextSideQuests) {
        this.nextSideQuests = nextSideQuests;
    }
    public void setStartingLocations(Map<String, List<Vector2D>> startingLocations) {
        this.startingLocations = startingLocations;
    }
    public Map<String, List<Vector2D>> getStartingLocations() {
        return startingLocations;
    }
    public void setRandomLocations(List<String> randomLocations) {
        this.randomLocations = randomLocations;
    }
    public List<String> getRandomLocations() {
        return randomLocations;
    }
    public void setStartingTile(String startingTile) {
        this.startingTile = startingTile;
    }
    public String getStartingTile() {
        return startingTile;
    }
    public void setMonsters(List<String[]> monsters) {
        this.monsters = monsters;
    }
    public List<String[]> getMonsters() {
        return monsters;
    }
    public void setOtherFigures(List<String[]> figures) {
        this.otherFigures = figures;
    }
    public List<String[]> getOtherFigures() {
        return otherFigures;
    }
    public void setMonsterTraits(List<String> monsterTraits) {
        this.monsterTraits = monsterTraits;
    }
    public List<String> getMonsterTraits() {
        return monsterTraits;
    }
    public void setAct(int act) {
        this.act = act;
    }
    public int getAct() {
        return act;
    }
    public void setStartingXP(int xp) {
        startingXP = xp;
    }
    public int getStartingXP() {
        return startingXP;
    }
    public void setGold(int gold) {
        this.gold = gold;
    }
    public int getGold() {
        return gold;
    }
    public void setTokens(List<DToken.DTokenDef> tokens) {
        this.tokens = tokens;
    }
    public void setDoors(List<String[]> doors) {
        this.doors = doors;
    }
    public List<DToken.DTokenDef> getTokens() {
        return tokens;
    }
    public List<String[]> getDoors() {
        return doors;
    }
    public void setRules(List<String[]> rules) {
        this.rules = rules;
    }
    public List<String[]> getRules() {
        return rules;
    }
    public void setGameOverConditions(ArrayList<GameOverCondition> gameOverConditions) {
        this.gameOverConditions = gameOverConditions;
    }
    public List<GameOverCondition> getGameOverConditions() {
        return gameOverConditions;
    }

    public List<DescentReward> getCommonRewards() {
        return commonRewards;
    }

    public List<DescentReward> getHeroRewards() {
        return heroRewards;
    }

    public List<DescentReward> getOverlordRewards() {
        return overlordRewards;
    }

    public void setCommonRewards(List<DescentReward> commonRewards) {
        this.commonRewards = commonRewards;
    }

    public void setOverlordRewards(List<DescentReward> overlordRewards) {
        this.overlordRewards = overlordRewards;
    }

    public void setHeroRewards(List<DescentReward> heroRewards) {
        this.heroRewards = heroRewards;
    }

    public Quest copy() {
        Quest q = new Quest();
        if (boards != null) q.boards = new ArrayList<>(boards);
        if (startingLocations != null) {
            q.startingLocations = new HashMap<>();
            for (Map.Entry<String, List<Vector2D>> e : startingLocations.entrySet()) {
                q.startingLocations.put(e.getKey(), new ArrayList<>(e.getValue()));
            }
        }
        q.startingTile = startingTile;
        q.name = name;
        if (monsters != null) {
            q.monsters = new ArrayList<>(Collections.nCopies(monsters.size(), null));
            Collections.copy(q.monsters, monsters);
        }
        if (otherFigures != null) {
            q.otherFigures = new ArrayList<>(Collections.nCopies(otherFigures.size(), null));
            Collections.copy(q.otherFigures, otherFigures);
        }
        if (monsterTraits != null) {
            q.monsterTraits = new ArrayList<>(Collections.nCopies(monsterTraits.size(), null));
            Collections.copy(q.monsterTraits, monsterTraits);
        }
        q.act = act;
        q.startingXP = startingXP;
        q.gold = gold;
        if (tokens != null)
        {
            q.tokens = new ArrayList<>();
            for (DToken.DTokenDef d : tokens) {
                q.tokens.add(d.copy());
            }
        }
        if (doors != null)
        {
            q.doors = new ArrayList<>(Collections.nCopies(doors.size(), null));
                Collections.copy(q.doors, doors);
        }
        if (randomLocations != null)
        {
            q.randomLocations = new ArrayList<>(List.copyOf(randomLocations));
        }
        if (rules != null)
        {
            q.rules = new ArrayList<>(List.copyOf(rules));
        }
        if (gameOverConditions != null)
        {
            q.gameOverConditions = new ArrayList<>();
            for (GameOverCondition g : gameOverConditions) {
                q.gameOverConditions.add(g.copy());
            }
        }

        if (overlordRewards != null)
        {
            q.overlordRewards = new ArrayList<>();
            for (DescentReward d : overlordRewards) {
                q.overlordRewards.add(d.copy());
            }
        }
        if (heroRewards != null)
        {
            q.heroRewards = new ArrayList<>();
            for (DescentReward d : heroRewards) {
                q.heroRewards.add(d.copy());
            }
        }
        if (commonRewards != null)
        {
            q.commonRewards = new ArrayList<>();
            for (DescentReward d : commonRewards) {
                q.commonRewards.add(d.copy());
            }
        }

        if (nextMainQuests != null)
        {
            q.nextMainQuests = new ArrayList<>();
            for (Quest d : nextMainQuests) {
                q.nextMainQuests.add(d.copy());
            }
        }
        if (nextSideQuests != null)
        {
            q.nextSideQuests = new ArrayList<>();
            for (Quest d : nextSideQuests) {
                q.nextSideQuests.add(d.copy());
            }
        }

        return q; // TODO
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Quest quest = (Quest) o;
        return act == quest.act && startingXP == quest.startingXP && gold == quest.gold &&
                Objects.equals(name, quest.name) && Objects.equals(monsters, quest.monsters) &&
                Objects.equals(monsterTraits, quest.monsterTraits) && Objects.equals(tokens, quest.tokens) &&
                Objects.equals(doors, quest.doors) && Objects.equals(rules, quest.rules) &&
                Objects.equals(gameOverConditions, quest.gameOverConditions) && Objects.equals(otherFigures, quest.otherFigures) &&
                Objects.equals(overlordRewards, quest.overlordRewards) && Objects.equals(heroRewards, quest.heroRewards) &&
                Objects.equals(commonRewards, quest.commonRewards) && Objects.equals(boards, quest.boards) &&
                Objects.equals(startingLocations, quest.startingLocations) && Objects.equals(startingTile, quest.startingTile) &&
                Objects.equals(nextMainQuests, quest.nextMainQuests) && Objects.equals(nextSideQuests, quest.nextSideQuests) &&
                Objects.equals(randomLocations, quest.randomLocations);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, monsters, monsterTraits, otherFigures, tokens, doors, rules, gameOverConditions, overlordRewards, heroRewards,
                commonRewards, boards, startingLocations, startingTile, randomLocations, nextMainQuests, nextSideQuests, act, startingXP, gold);
    }
}
