package games.descent2e.actions.tokens;

import core.AbstractGameState;
import core.components.Card;
import core.components.Deck;
import core.components.GridBoard;
import core.properties.PropertyString;
import games.descent2e.DescentGameState;
import games.descent2e.DescentTypes;
import games.descent2e.actions.Triggers;
import games.descent2e.actions.searchcards.UsePowerPotion;
import games.descent2e.actions.searchcards.UseWardingTalisman;
import games.descent2e.components.Hero;
import games.descent2e.components.DescentCard;
import games.descent2e.components.cards.SearchCard;
import games.descent2e.components.cards.ShopCard;
import games.descent2e.components.tokens.DToken;
import utilities.Vector2D;

import java.util.Collections;
import java.util.List;

import static utilities.Utils.getNeighbourhood;

/**
 * Draw random search card and add to player
 */
public class Search extends TokenAction<Search> {
    protected boolean freeSearch = false;
    String item;
    public Search() {
        super(-1, Triggers.ACTION_POINT_SPEND);
    }

    @Override
    public Search _copy() {
        Search search = new Search();
        copyComponentsTo(search);
        return search;
    }

    public void copyComponentsTo(Search action) {
        action.freeSearch = freeSearch;
        action.item = item;
    }

    @Override
    public boolean canExecute(DescentGameState gs) {
        // Can only execute if player adjacent to search token
        Hero hero = (Hero) gs.getActingFigure();
        if (!freeSearch && hero.getNActionsExecuted().isMaximum()) return false;
        Vector2D loc = hero.getPosition();
        GridBoard board = gs.getMasterBoard();
        List<Vector2D> neighbours = getNeighbourhood(loc.getX(), loc.getY(), board.getWidth(), board.getHeight(), true);
        neighbours.add(loc);
        for (DToken token: gs.getTokens()) {
            if (token.getDescentTokenType() == DescentTypes.DescentToken.Search && neighbours.contains(token.getPosition())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        return super.equals(o) && o instanceof Search
                && ((Search) o).freeSearch == freeSearch && ((Search) o).item == item;
    }

    @Override
    public String getString(AbstractGameState gameState) {
        return toString();
    }

    @Override
    public String toString() {
        return "Search";
    }

    @Override
    public boolean execute(DescentGameState gs) {

        Hero f = (Hero) gs.getActingFigure();
        DToken searchToken = (DToken) gs.getComponentById(tokenID);

        if (!freeSearch)
            f.getNActionsExecuted().increment();

        if (checkSearchRules(gs, f)) {
            searchToken.setPosition(null);  // Take off the map
            return true;
        }

        Deck<Card> searchCards = gs.getSearchCards();
        if (searchCards != null) {
            SearchCard card = (SearchCard) searchCards.draw();
            if (card.getComponentName().equals("Treasure Chest")) {
                boolean added = getShopItem(gs, f);
                if (added) {
                    searchToken.setPosition(null);  // Take off the map
                }
                return added;
            }
            else if (!card.getComponentName().equals("Nothing")) {
                DescentCard c = new DescentCard(card);
                boolean added = f.getInventory().add(c);
                if (added) {
                    searchToken.setPosition(null);  // Take off the map
                    setItemAbilities(gs, f, c);
                }
                return added;
            }
            searchToken.setPosition(null);  // Take off the map
            return true;
        }
        return false;
    }

    boolean checkSearchRules(DescentGameState dgs, Hero f) {
        for (String[] rule : dgs.getCurrentQuest().getRules()) {
            if (rule[1].toUpperCase().contains("SEARCH")) {
                switch (rule[2].split(":")[0]) {
                    case "Give" -> {
                        for (DToken token : dgs.getTokens()) {
                            if (token.getDescentTokenType().name().equals(rule[2].split(":")[1])) {
                                if (token.getOwnerId() != -1) return false;
                                // If there's a random chance, we have to roll for it
                                if (rule[2].split(":").length > 2) {
                                    String targetName = rule[2].split(":")[2];
                                    if (targetName.equalsIgnoreCase("Random")) {
                                        List<DToken> searches = dgs.getTokens().stream().filter(t -> t.getTokenType().equals(((DToken) dgs.getComponentById(tokenID)).getTokenType())).toList();
                                        List<DToken> remaining = new java.util.ArrayList<>(searches.stream().filter(t -> t.getPosition() != null).toList());
                                        Collections.shuffle(remaining);
                                        if (remaining.get(0).getComponentID() != tokenID)
                                            return false;
                                    }
                                    else {
                                        if (!dgs.getComponentById(tokenID).getComponentName().equalsIgnoreCase(targetName))
                                            return false;
                                    }
                                }
                                token.setOwnerId(f.getComponentID(), dgs);
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    public String getItemID() {
        return item;
    }

    public void setItemID(DescentGameState dgs) {
        // Set to the next search card to be drawn
        this.item = dgs.getSearchCards().get(0).getComponentName();
    }

    public static boolean getShopItem(DescentGameState dgs, Hero f)
    {
        Deck<Card> shopCards;
        if (dgs.getCurrentQuest().getAct() == 1)
            shopCards = dgs.getAct1ShopCards();
        else
            shopCards = dgs.getAct2ShopCards();

        if (shopCards.getSize() == 0)
            return false;
        ShopCard card = (ShopCard) shopCards.draw();
        return f.getInventory().add(new DescentCard(card));
    }

    public static void setItemAbilities(DescentGameState dgs, Hero hero, DescentCard card)
    {
        switch (((PropertyString) card.getProperty("name")).value) {

            case "Power Potion" -> {
                UsePowerPotion powerPotion = new UsePowerPotion(hero.getComponentID(), card.getComponentID());
                if (!hero.getAbilities().contains(powerPotion))
                    hero.addAbility(powerPotion);
            }

            case "Warding Talisman" -> {
                UseWardingTalisman talisman = new UseWardingTalisman(hero.getComponentID(), card.getComponentID());
                if (!hero.getAbilities().contains(talisman))
                    hero.addAbility(talisman);
            }
        }
    }
}
