package games.renaissance;

import games.renaissance.components.WorkshopCard;

public final class RenaissanceUtils {
    private RenaissanceUtils() {}

    public static void removeMarketWorkshop(RenaissanceGameState state, WorkshopCard card) {
        int tier = card.getTier();
        state.getMarket(tier).remove(card);
        if (state.getDrawDeck(tier).getSize() > 0) state.getMarket(tier).addToBottom(state.getDrawDeck(tier).draw());
    }
}
