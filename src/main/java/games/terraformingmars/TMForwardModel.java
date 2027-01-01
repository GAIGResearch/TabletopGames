package games.terraformingmars;

import core.AbstractGameState;
import core.CoreConstants;
import core.StandardForwardModel;
import core.actions.AbstractAction;
import core.components.Counter;
import core.components.Deck;
import core.components.grid.SparseGrid;
import games.terraformingmars.actions.*;
import games.terraformingmars.components.Award;
import games.terraformingmars.components.Milestone;
import games.terraformingmars.components.TMCard;
import games.terraformingmars.components.TMMapTile;
import games.terraformingmars.rules.requirements.TagOnCardRequirement;
import utilities.Vector2D;

import java.util.*;

import static games.terraformingmars.TMGameState.TMPhase.*;
import static games.terraformingmars.TMTypes.Resource.MegaCredit;
import static games.terraformingmars.TMTypes.Resource.TR;
import static games.terraformingmars.TMTypes.StandardProject.*;
import static games.terraformingmars.TMTypes.ActionType.*;

public class TMForwardModel extends StandardForwardModel {

    @Override
    protected void _setup(AbstractGameState firstState) {
        TMGameState gs = (TMGameState) firstState;
        TMGameParameters params = (TMGameParameters) firstState.getGameParameters();

        gs.playerResources = new HashMap[gs.getNPlayers()];
        gs.playerProduction = new HashMap[gs.getNPlayers()];
        gs.playerResourceMap = new HashSet[gs.getNPlayers()];
        gs.playerDiscountEffects = new HashMap[gs.getNPlayers()];
        gs.playerResourceIncreaseGen = new HashMap[gs.getNPlayers()];

        for (int i = 0; i < gs.getNPlayers(); i++) {
            gs.playerResources[i] = new LinkedHashMap<>();
            gs.playerProduction[i] = new LinkedHashMap<>();
            gs.playerResourceIncreaseGen[i] = new LinkedHashMap<>();
            for (TMTypes.Resource res : TMTypes.Resource.values()) {
                int startingRes = params.startingResources.get(res);
                if (res == TR && gs.getNPlayers() == 1) {
                    startingRes = params.soloTR;
                }
                gs.playerResources[i].put(res, new Counter(startingRes, 0, params.maxPoints, res.toString() + "-" + i));
                if (params.startingProduction.containsKey(res)) {
                    int startingProduction = params.startingProduction.get(res);
                    if (params.expansions.contains(TMTypes.Expansion.CorporateEra))
                        startingProduction = 0;  // No production in corporate era
                    gs.playerProduction[i].put(res, new Counter(startingProduction, params.minimumProduction.get(res), params.maxPoints, res + "-prod-" + i));
                }
                gs.playerResourceIncreaseGen[i].put(res, false);
            }
            gs.playerResourceMap[i] = new LinkedHashSet<>();
            // By default, players can exchange steel for X MC and titanium for X MC. More may be added
            gs.playerResourceMap[i].add(new TMGameState.ResourceMapping(TMTypes.Resource.Steel, TMTypes.Resource.MegaCredit, params.nSteelMC, new TagOnCardRequirement(new TMTypes.Tag[]{TMTypes.Tag.Building})));
            gs.playerResourceMap[i].add(new TMGameState.ResourceMapping(TMTypes.Resource.Titanium, TMTypes.Resource.MegaCredit, params.nTitaniumMC, new TagOnCardRequirement(new TMTypes.Tag[]{TMTypes.Tag.Space})));

            // Set up player discount maps
            gs.playerDiscountEffects[i] = new LinkedHashMap<>();
        }

        gs.projectCards = new Deck<>("Projects", CoreConstants.VisibilityMode.HIDDEN_TO_ALL);
        gs.corpCards = new Deck<>("Corporations", CoreConstants.VisibilityMode.HIDDEN_TO_ALL);
        gs.discardCards = new Deck<>("Discard", CoreConstants.VisibilityMode.HIDDEN_TO_ALL);

        // Load info from expansions (includes base)
        gs.board = SparseGrid.instantiateFullyObservable("Mars");
        gs.extraTiles = new ArrayList<>();
        gs.bonuses = new LinkedHashSet<>();
        gs.milestones = new LinkedHashSet<>();
        gs.awards = new LinkedHashSet<>();
        gs.globalParameters = new LinkedHashMap<>();

        // Load base
        TMTypes.Expansion.Base.loadProjectCards(gs.projectCards);
        TMTypes.Expansion.Base.loadCorpCards(gs.corpCards);
        TMTypes.Expansion.Base.loadBoard(gs.board, gs.extraTiles, gs.bonuses, gs.milestones, gs.awards, gs.globalParameters);

        if (params.expansions.contains(TMTypes.Expansion.Hellas) || params.expansions.contains(TMTypes.Expansion.Elysium)) {
            // Clear milestones and awards, they'll be replaced by these expansions
            gs.milestones.clear();
            gs.awards.clear();
        }

        for (TMTypes.Expansion e : params.expansions) {
            if (e != TMTypes.Expansion.Hellas && e != TMTypes.Expansion.Elysium) {
                // Hellas and Elysium don't have project or corporation cards
                e.loadProjectCards(gs.projectCards);
                e.loadCorpCards(gs.corpCards);
            }
            e.loadBoard(gs.board, gs.extraTiles, gs.bonuses, gs.milestones, gs.awards, gs.globalParameters);
        }

//        TMCard cccc = null;
//        try {
//            GsonBuilder gsonBuilder = new GsonBuilder()
//                    .registerTypeAdapter(Requirement.class, new SimpleSerializer<Requirement>())
//                    .registerTypeAdapter(Effect.class, new SimpleSerializer<Effect>())
//                    .registerTypeAdapter(Discount.class, new Discount())
//                    .registerTypeAdapter(TMAction.class, new SimpleSerializer<TMAction>())
//                    ;
//
////            GsonBuilder gsonBuilder = new GsonBuilder().registerTypeAdapter(Requirement.class, new RequirementJSONSerializer());
//            Gson gson = gsonBuilder.setPrettyPrinting().create();
//
//            FileWriter fw = new FileWriter("data/terraformingmars/projectCards/jsonCardsCORP.json");
//            fw.write("[");
//            for (TMCard c: gs.projectCards.getComponents()) {
//                cccc = c;
//                TMCard cCopy = c.copySerializable();
//                String jsonString = gson.toJson(cCopy);
//                fw.write(jsonString + ",");
//                System.out.println(jsonString);
//                fw.flush();
//            }
//            fw.write("]");
//            fw.flush();
//            fw.close();
//        } catch (Exception e) {
//            e.printStackTrace();
//            System.out.println(cccc.toString());
//        }

        if (gs.getNPlayers() == 1) {
            // Disable milestones and awards for solo play
            gs.milestones = new LinkedHashSet<>();
            gs.awards = new LinkedHashSet<>();
        }

        // Shuffle dekcs
        gs.projectCards.shuffle(gs.getRnd());
        gs.corpCards.shuffle(gs.getRnd());

        HashMap<TMTypes.Tag, Counter>[] playerCardsPlayedTags;
        HashSet<AbstractAction>[] playerCardsPlayedEffects;
        HashSet<AbstractAction>[] playerCardsPlayedActions;
        HashMap<TMTypes.CardType, Counter>[] playerCardsPlayedTypes;
        HashMap<TMTypes.Tile, Counter>[] tilesPlaced;

        gs.playerCorporations = new TMCard[gs.getNPlayers()];
        gs.playerCardChoice = new Deck[gs.getNPlayers()];
        gs.playerHands = new Deck[gs.getNPlayers()];
        gs.playerComplicatedPointCards = new Deck[gs.getNPlayers()];
        gs.playedCards = new Deck[gs.getNPlayers()];
        gs.playerCardPoints = new Counter[gs.getNPlayers()];
        for (int i = 0; i < gs.getNPlayers(); i++) {
            gs.playerHands[i] = new Deck<>("Hand of p" + i, i, CoreConstants.VisibilityMode.VISIBLE_TO_OWNER);
            gs.playerCardChoice[i] = new Deck<>("Card Choice for p" + i, i, CoreConstants.VisibilityMode.VISIBLE_TO_OWNER);
            gs.playerComplicatedPointCards[i] = new Deck<>("Resource or Points Cards Played by p" + i, i, CoreConstants.VisibilityMode.VISIBLE_TO_ALL);
            gs.playedCards[i] = new Deck<>("Other Cards Played by p" + i, i, CoreConstants.VisibilityMode.VISIBLE_TO_ALL);
            gs.playerCardPoints[i] = new Counter(0, 0, params.maxPoints, "Points of p" + i);
        }

        gs.playerTilesPlaced = new HashMap[gs.getNPlayers()];
        gs.playerCardsPlayedTypes = new HashMap[gs.getNPlayers()];
        gs.playerCardsPlayedTags = new HashMap[gs.getNPlayers()];
        gs.playerExtraActions = new HashSet[gs.getNPlayers()];
        gs.playerPersistingEffects = new HashSet[gs.getNPlayers()];
        for (int i = 0; i < gs.getNPlayers(); i++) {
            gs.playerTilesPlaced[i] = new LinkedHashMap<>();
            for (TMTypes.Tile t : TMTypes.Tile.values()) {
                gs.playerTilesPlaced[i].put(t, new Counter(0, 0, params.maxPoints, t.name() + " tiles placed player " + i));
            }
            gs.playerCardsPlayedTypes[i] = new LinkedHashMap<>();
            for (TMTypes.CardType t : TMTypes.CardType.values()) {
                gs.playerCardsPlayedTypes[i].put(t, new Counter(0, 0, params.maxPoints, t.name() + " cards played player " + i));
            }
            gs.playerCardsPlayedTags[i] = new LinkedHashMap<>();
            for (TMTypes.Tag t : TMTypes.Tag.values()) {
                gs.playerCardsPlayedTags[i].put(t, new Counter(0, 0, params.maxPoints, t.name() + " cards played player " + i));
            }
            gs.playerExtraActions[i] = new LinkedHashSet<>();
            gs.playerPersistingEffects[i] = new LinkedHashSet<>();
        }

        gs.nActionsTaken = 0;
        gs.nPassed = 0;
        gs.playerChoices = new TMAction[gs.getNPlayers()];
        gs.passed = new boolean[gs.getNPlayers()];

        gs.nAwardsFunded = new Counter(0, 0, params.nCostAwards.length, "Awards funded");
        gs.nMilestonesClaimed = new Counter(0, 0, params.nCostMilestone.length, "Milestones claimed");

        // First thing to do is select corporations
        gs.setGamePhase(CorporationSelect);
        for (int i = 0; i < gs.getNPlayers(); i++) {
            // TODO: remove, used for testing corps
//            for (TMCard c: gs.corpCards.getComponents()) {
//                if (c.getComponentName().equals("UNITED NATIONS MARS INITIATIVE")) {
//                    gs.playerCardChoice[i].add(c);
//                }
//            }
            for (int j = 0; j < params.nCorpChoiceStart; j++) {
                gs.playerCardChoice[i].add(gs.corpCards.pick(0));
            }
        }

        // Solo setup: place X cities randomly, with 1 greenery adjacent each (no oxygen increase)
        if (gs.getNPlayers() == 1) {
            gs.setTurnOwner(1);
            for (int i = 0; i < params.soloCities; i++) {
                // Place city + greenery adjacent
                PlaceTile pt = new PlaceTile(1, TMTypes.Tile.City, TMTypes.MapTileType.Ground, true);
                List<AbstractAction> actions = pt._computeAvailableActions(gs);
                PlaceTile action = (PlaceTile) actions.get(gs.getRnd().nextInt(actions.size()));
                action.execute(gs);
                TMMapTile mt = gs.getMapTile(action.mapTileID);
                List<Vector2D> neighbours = PlaceTile.getNeighbours(new Vector2D(mt.getX(), mt.getY()));
                boolean placed = false;
                while (!placed) {
                    Vector2D v = neighbours.get(gs.getRnd().nextInt(neighbours.size()));
                    TMMapTile mtn = gs.getTile(v.getX(), v.getY());
                    if (mtn != null && mtn.getOwnerId() == -1 && mtn.getTileType() == TMTypes.MapTileType.Ground) {
                        gs.setTilePlaced(mtn, TMTypes.Tile.Greenery);
                        placed = true;
                    }
                }
            }
            gs.setTurnOwner(0);
            gs.globalParameters.get(TMTypes.GlobalParameter.Oxygen).setValue(0);
        }

        gs.generation = 1;
    }

    @Override
    protected void _afterAction(AbstractGameState currentState, AbstractAction action) {
        TMGameState gs = (TMGameState) currentState;
        TMGameParameters params = (TMGameParameters) gs.getGameParameters();

        if (gs.isCardChoicePhase()) {
            afterCardChoice(gs);
            return;
        }

        // The turn passes to the next player once the turn owner has used all their actions, or passed
        if (gs.isTurnComplete()) {
            gs.nActionsTaken = 0;
            endPlayerTurn(gs, nextPlayer(gs));
        }

        if (gs.getGamePhase() == Actions) {
            // Check if finished: all players passed
            if (gs.nPassed == gs.getNPlayers()) {
                // Production
                for (int i = 0; i < gs.getNPlayers(); i++) {
                    // First, energy turns to heat
                    gs.getPlayerResources()[i].get(TMTypes.Resource.Heat).increment(gs.getPlayerResources()[i].get(TMTypes.Resource.Energy).getValue());
                    gs.getPlayerResources()[i].get(TMTypes.Resource.Energy).setValue(0);
                    // Then, all production values are added to resources
                    for (TMTypes.Resource res : TMTypes.Resource.values()) {
                        if (res.isPlayerBoardRes()) {
                            gs.getPlayerResources()[i].get(res).increment(gs.getPlayerProduction()[i].get(res).getValue());
                        }
                    }
                    // TR also adds to mega credits
                    gs.getPlayerResources()[i].get(TMTypes.Resource.MegaCredit).increment(gs.playerResources[i].get(TR).getValue());
                }

                // Check game end before next research phase
                if (checkGameEnd(gs)) {

                    if (gs.getNPlayers() == 1) {
                        // If solo, game goes for 14 generations regardless of global parameters
                        CoreConstants.GameResult won = CoreConstants.GameResult.WIN_GAME;
                        for (TMTypes.GlobalParameter p : gs.globalParameters.keySet()) {
                            if (p != null && p.countsForEndGame() && !gs.globalParameters.get(p).isMaximum())
                                won = CoreConstants.GameResult.LOSE_GAME;
                        }
                        gs.setGameStatus(CoreConstants.GameResult.GAME_END);
                        gs.setPlayerResult(won, 0);
                    } else {
                        endGame(gs);
                    }

                    return;
                }

                // Move to research phase
                endRoundAndResetPasses(gs);
                gs.setGamePhase(Research);
                for (int j = 0; j < params.nProjectsResearch; j++) {
                    for (int i = 0; i < gs.getNPlayers(); i++) {
                        TMCard c = gs.drawCard();
                        if (c != null) {
                            gs.playerCardChoice[i].add(c);
                        } else {
                            break;
                        }
                    }
                }
                for (int i = 0; i < gs.getNPlayers(); i++) {
                    // Mark player actions unused
                    for (TMCard c : gs.playerComplicatedPointCards[i].getComponents()) {
                        c.actionPlayed = false;
                    }
                    if (gs.playerCorporations[i] != null) {
                        gs.playerCorporations[i].actionPlayed = false;
                    }
                    // Reset resource increase
                    for (TMTypes.Resource res : TMTypes.Resource.values()) {
                        gs.playerResourceIncreaseGen[i].put(res, false);
                    }
                }

                // Next generation
                gs.generation++;
                startCardChoice(gs);
            }
        }
    }

    /**
     * Executes the players' choices once everyone has made one, and then moves on to the next card or phase.
     */
    private void afterCardChoice(TMGameState gs) {
        // no choices are waiting if a player has just decided how to pay for their card
        boolean choicesWaiting = Arrays.stream(gs.playerChoices).anyMatch(Objects::nonNull);
        if (choicesWaiting) {
            List<Integer> stillToChoose = gs.getPlayersStillToChoose();
            if (!stillToChoose.isEmpty()) {
                gs.setTurnOwner(stillToChoose.getFirst());
                return;
            }
            carryOutChoices(gs);
            if (gs.isActionInProgress()) return;
        }

        if (gs.getGamePhase() == CorporationSelect) {
            TMGameParameters params = (TMGameParameters) gs.getGameParameters();
            gs.setGamePhase(Research);
            endRoundAndResetPasses(gs);
            for (int i = 0; i < gs.getNPlayers(); i++) {
                for (int j = 0; j < params.nProjectsStart; j++) {
                    gs.playerCardChoice[i].add(gs.drawCard());
                }
                // TODO: remove, used for testing specific cards
//                    for (TMCard c: gs.projectCards.getComponents()) {
//                        if (c.getComponentName().equalsIgnoreCase("search for life")) {
//                            gs.playerCardChoice[i].add(c);
//                        }
//                    }
            }
            startCardChoice(gs);
        } else if (gs.getPlayersStillToChoose().isEmpty()) {
            startActions(gs);
        } else {
            endPlayerTurn(gs, gs.getPlayersStillToChoose().getFirst());
        }
    }

    private void carryOutChoices(TMGameState gs) {
        // A player who can pay with something other than MegaCredits (Helion, with heat) goes last, as they will then
        // have to decide how to pay. The others go in player order.
        List<Integer> order = new ArrayList<>();
        List<Integer> decideHowToPay = new ArrayList<>();
        for (int p = 0; p < gs.getNPlayers(); p++) {
            if (gs.playerChoices[p] == null) continue;
            if (gs.playerChoices[p] instanceof PayForAction && !gs.canPlayerTransform(p, null, null, MegaCredit).isEmpty())
                decideHowToPay.add(p);
            else
                order.add(p);
        }
        order.addAll(decideHowToPay);
        for (int p : order) {
            if (gs.isActionInProgress())
                throw new AssertionError("Only the last choice to be carried out may need a further decision");
            TMAction choice = gs.playerChoices[p];
            gs.playerChoices[p] = null;
            // the effects of a corporation apply to the current player
            gs.setTurnOwner(p);
            choice.execute(gs);
        }
    }

    private void startCardChoice(TMGameState gs) {
        List<Integer> toChoose = gs.getPlayersStillToChoose();
        // there may have been no project cards left to deal
        if (toChoose.isEmpty())
            startActions(gs);
        else
            gs.setTurnOwner(toChoose.getFirst());
    }

    private void startActions(TMGameState gs) {
        gs.setGamePhase(Actions);
        endRoundAndResetPasses(gs);
    }

    private int nextPlayer(TMGameState gs) {
        int next = (gs.getTurnOwner() + 1) % gs.getNPlayers();
        // Players who have passed are skipped, until all have passed
        if (gs.nPassed < gs.getNPlayers()) {
            while (gs.passed[next]) {
                next = (next + 1) % gs.getNPlayers();
            }
        }
        return next;
    }

    /**
     * A round is one phase of a generation (corporation selection, research or actions).
     */
    private void endRoundAndResetPasses(TMGameState gs) {
        super.endRound(gs);
        Arrays.fill(gs.passed, false);
        gs.nPassed = 0;
        gs.nActionsTaken = 0;
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState) {
        return _computeAvailableActions(gameState, gameState.getCurrentPlayer());
    }

    @Override
    protected List<AbstractAction> _computeAvailableActions(AbstractGameState gameState, int activePlayer) {
        // play a card (if valid), standard projects, claim milestone, fund award, card actions, 8 plants -> greenery, 8 heat -> temperature, pass
        // event cards are face-down after played, tags don't apply!
        ArrayList<AbstractAction> actions = new ArrayList<>();
        TMGameState gs = (TMGameState) gameState;
        TMGameParameters params = (TMGameParameters) gs.getGameParameters();
        boolean cardChoice = gs.isCardChoicePhase();
        int player = cardChoice ? activePlayer : gs.getCurrentPlayer();

        List<AbstractAction> possibleActions = getAllActions(gs, player);

        // Wrap actions that can actually be played and must be paid for
        for (AbstractAction aa : possibleActions) {
            if (aa != null && ((TMAction) aa).canBePlayed(gs)) {
                // Copy, as some actions (e.g. card actions) are held in the game state, and executing them changes them
                TMAction a = (TMAction) aa.copy();
                if (a.getCost() != 0) {
                    a = new PayForAction(player, a);
                }
                actions.add(cardChoice ? new ChooseCard(player, a) : a);
            }
        }

        return actions;
    }

    /**
     * Bypass regular computeActions function call to list all actions possible in the current state, some of which
     * might not be playable at the moment. Requirements list on the action informs of why an action is not playable.
     * Used to display full information in the GUI for unplayable (but possible) actions.
     *
     * @param gs - current state
     * @return - list of all actions available, playable and not playable
     */
    public List<AbstractAction> getAllActions(TMGameState gs) {
        return getAllActions(gs, gs.getCurrentPlayer());
    }

    /**
     * As getAllActions(gs), but for the given player. This must be the current player unless all players are
     * choosing cards simultaneously.
     */
    public List<AbstractAction> getAllActions(TMGameState gs, int player) {
        // If there is an action in progress (see IExtendedSequence), then delegate to that
        // Regular game loop calls will not reach here, but external calls (e.g. GUI, agents) will and need correct info
        if (gs.isActionInProgress()) {
            return gs.getActionsInProgress().peek()._computeAvailableActions(gs);
        }

        // Calculate all actions

        TMGameParameters params = (TMGameParameters) gs.getGameParameters();
        List<AbstractAction> possibleActions = new ArrayList<>();

        if (gs.isCardChoicePhase()) {
            if (!gs.getPlayersStillToChoose().contains(player))
                return possibleActions;
            Deck<TMCard> cardChoice = gs.getPlayerCardChoice()[player];
            if (gs.getGamePhase() == CorporationSelect) {
                for (int i = 0; i < cardChoice.getSize(); i++) {
                    possibleActions.add(new BuyCard(player, cardChoice.get(i).getComponentID(), 0));
                }
            } else {
                // decide one card at a time
                cardChoice.get(0).actionPlayed = false;
                BuyCard a = new BuyCard(player, cardChoice.get(0).getComponentID(), params.getProjectPurchaseCost());
                if (a.canBePlayed(gs)) {
                    possibleActions.add(a);
                }
                possibleActions.add(new DiscardCard(player, cardChoice.get(0).getComponentID(), true));
            }
        } else {

            if (gs.generation == 1) {
                // Check if any players have decided first action from corporations
                TMCard corpCard = gs.playerCorporations[player];
                if (corpCard.firstAction != null && !corpCard.firstActionExecuted) {
                    possibleActions.add(corpCard.firstAction);
                    return possibleActions;
                }
            }

            possibleActions.add(new TMAction(player));  // Can always just pass

            // Play a card actions
            for (int i = 0; i < gs.playerHands[player].getSize(); i++) {
                possibleActions.add(new PlayCard(player, gs.playerHands[player].get(i), false));
            }

            // Buy a standard project
            // - Discard cards for MC
            if (gs.playerHands[player].getSize() > 0) {
                possibleActions.add(new SellProjects(player));
            }

            // - Increase energy production 1 step for 11 MC
            possibleActions.add(new ModifyPlayerResource(PowerPlant, params.getnCostSPEnergy(), player, 1, TMTypes.Resource.Energy));

            // - Increase temperature 1 step for 14 MC
            possibleActions.add(new ModifyGlobalParameter(StandardProject, TMTypes.Resource.MegaCredit, params.getnCostSPTemp(), TMTypes.GlobalParameter.Temperature, 1, false));

            // - Place ocean tile for 18 MC
            possibleActions.add(new PlaceTile(Aquifer, params.getnCostSPOcean(), player, TMTypes.Tile.Ocean, TMTypes.MapTileType.Ocean));

            // - Place greenery tile for 23 MC
            possibleActions.add(new PlaceTile(Greenery, params.getnCostSPGreenery(), player, TMTypes.Tile.Greenery, TMTypes.MapTileType.Ground));

            // - Place city tile and increase MC prod by 1 for 25 MC
            TMAction a1 = new PlaceTile(player, TMTypes.Tile.City, TMTypes.MapTileType.Ground, true);
            TMAction a2 = new ModifyPlayerResource(player, params.nSPCityMCGain, TMTypes.Resource.MegaCredit, true);
            possibleActions.add(new CompoundAction(StandardProject, player, new TMAction[]{a1, a2}, params.nCostSPCity));

            // - Air Scraping, increase Venus parameter for 15MC, if Venus expansion enabled
            if (params.expansions.contains(TMTypes.Expansion.Venus)) {
                possibleActions.add(new ModifyGlobalParameter(StandardProject, MegaCredit, params.nCostVenus, TMTypes.GlobalParameter.Venus, 1, false));
            }

            // Claim a milestone
            int nMilestonesClaimed = gs.getnMilestonesClaimed().getValue();
            int milestoneCost = 0;
            if (!gs.getnMilestonesClaimed().isMaximum()) milestoneCost = params.getnCostMilestone()[nMilestonesClaimed];
            for (Milestone m : gs.milestones) {
                possibleActions.add(new ClaimAwardMilestone(player, m, milestoneCost));
            }
            // Fund an award
            int nAwardsFunded = gs.getnAwardsFunded().getValue();
            int awardCost = 0;
            if (!gs.getnAwardsFunded().isMaximum()) awardCost = params.getnCostAwards()[nAwardsFunded];
            for (Award a : gs.awards) {
                possibleActions.add(new ClaimAwardMilestone(player, a, awardCost));
            }

            // Use an active card action  - only 1, mark as used, then mark unused at the beginning of next generation
            possibleActions.addAll(gs.playerExtraActions[player]);

            // 8 plants into greenery tile
            possibleActions.add(new PlaceTile(TMTypes.BasicResourceAction.PlantToGreenery, params.getnCostGreeneryPlant(), player, TMTypes.Tile.Greenery, TMTypes.MapTileType.Ground));
            // 8 heat into temperature increase
            possibleActions.add(new ModifyGlobalParameter(BasicResourceAction, TMTypes.Resource.Heat, params.getnCostTempHeat(), TMTypes.GlobalParameter.Temperature, 1, false));
        }

        return possibleActions;
    }

    @Override
    protected void illegalActionPlayed(AbstractGameState gameState, AbstractAction action) {
        // passing is not an option while choosing cards
        if (((TMGameState) gameState).isCardChoicePhase())
            super.illegalActionPlayed(gameState, action);
        else
            next(gameState, new TMAction(gameState.getCurrentPlayer()));
    }

    private boolean checkGameEnd(TMGameState gs) {
        boolean ended = true;
        if (gs.getNPlayers() == 1) {
            // If solo, game goes for 14 generations regardless of global parameters
            if (gs.generation < ((TMGameParameters) gs.getGameParameters()).soloMaxGen) ended = false;
        } else {
            for (TMTypes.GlobalParameter p : gs.globalParameters.keySet()) {
                if (p != null && p.countsForEndGame() && !gs.globalParameters.get(p).isMaximum()) ended = false;
            }
        }
//        if (!ended && gs.generation >= 50) ended = true;  // set max generation threshold
        return ended;
    }
}
