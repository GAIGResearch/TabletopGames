package games;

import core.AbstractForwardModel;
import core.AbstractGameState;
import core.AbstractParameters;
import core.Game;
import core.rules.AbstractRuleBasedForwardModel;
import games.XIIScripta.XIIGUIManager;
import games.XIIScripta.XIIParameters;
import games.backgammon.*;
import games.backgammon.gui.BGGUIManager;
import games.battlelore.BattleloreForwardModel;
import games.battlelore.BattleloreGameParameters;
import games.battlelore.BattleloreGameState;
import games.battlelore.gui.BattleloreGUI;
import games.blackjack.BlackjackForwardModel;
import games.blackjack.BlackjackGameState;
import games.blackjack.BlackjackParameters;
import games.blackjack.gui.BlackjackGUIManager;
import games.leducpoker.LeducPokerForwardModel;
import games.leducpoker.LeducPokerGameState;
import games.leducpoker.LeducPokerParameters;
import games.leducpoker.gui.LeducPokerGUIManager;
import games.goofspiel.GoofspielForwardModel;
import games.goofspiel.GoofspielGameState;
import games.goofspiel.GoofspielParameters;
import games.goofspiel.gui.GoofspielGUIManager;
import games.cantstop.CantStopForwardModel;
import games.cantstop.CantStopGameState;
import games.cantstop.CantStopParameters;
import games.cantstop.gui.CantStopGUIManager;
import games.catan.CatanForwardModel;
import games.catan.CatanGameState;
import games.catan.CatanParameters;
import games.catan.gui.CatanGUI;
import games.chinesecheckers.CCForwardModel;
import games.chinesecheckers.CCGameState;
import games.chinesecheckers.CCParameters;
import games.agram.AgramForwardModel;
import games.agram.gui.AgramGUIManager;
import games.agram.AgramGameState;
import games.agram.AgramParameters;
import games.cuckoo.CuckooForwardModel;
import games.cuckoo.CuckooGameState;
import games.cuckoo.CuckooParameters;
import games.cuckoo.gui.CuckooGUIManager;
import games.golfsix.GolfSixForwardModel;
import games.golfsix.GolfSixGameState;
import games.golfsix.GolfSixParameters;
import games.golfsix.gui.GolfSixGUIManager;
import games.euchre.EuchreForwardModel;
import games.euchre.EuchreGameState;
import games.euchre.EuchreParameters;
import games.euchre.gui.EuchreGUIManager;
import games.whist.WhistForwardModel;
import games.whist.WhistGameState;
import games.whist.WhistParameters;
import games.whist.gui.WhistGUIManager;
import games.sagaland.SagalandForwardModel;
import games.sagaland.SagalandGameState;
import games.sagaland.SagalandParameters;
import games.sagaland.gui.SagalandGUIManager;
import games.scarto.ScartoForwardModel;
import games.scarto.ScartoGameState;
import games.scarto.ScartoParameters;
import games.scarto.gui.ScartoGUIManager;
import games.scotlandyard.ScotlandYardForwardModel;
import games.scotlandyard.ScotlandYardGameState;
import games.scotlandyard.ScotlandYardParameters;
import games.scotlandyard.gui.ScotlandYardGUIManager;
import games.railwayrivals.RailwayRivalsForwardModel;
import games.railwayrivals.RailwayRivalsGameState;
import games.railwayrivals.RailwayRivalsParameters;
import games.railwayrivals.gui.RailwayRivalsGUIManager;
import games.scopa.ScopaForwardModel;
import games.scopa.ScopaGameState;
import games.scopa.ScopaParameters;
import games.scopa.gui.ScopaGUIManager;
import games.skitgubbe.SkitgubbeForwardModel;
import games.skitgubbe.SkitgubbeGameState;
import games.skitgubbe.SkitgubbeParameters;
import games.skitgubbe.gui.SkitgubbeGUIManager;
import games.schwimmen.SchwimmenForwardModel;
import games.schwimmen.SchwimmenGameState;
import games.schwimmen.gui.SchwimmenGUIManager;
import games.schwimmen.SchwimmenParameters;
import games.sueca.SuecaForwardModel;
import games.sueca.SuecaGameState;
import games.sueca.SuecaParameters;
import games.sueca.gui.SuecaGUIManager;
import games.klaverjassen.KlaverjassenForwardModel;
import games.klaverjassen.KlaverjassenGameState;
import games.klaverjassen.KlaverjassenParameters;
import games.klaverjassen.gui.KlaverjassenGUIManager;
import games.chinesecheckers.gui.CCGUIManager;
import games.chess.ChessForwardModel;
import games.chess.ChessGameState;
import games.chess.ChessParameters;
import games.chess.ChessGUIManager;
import games.cribbage.CribbageForwardModel;
import games.cribbage.gui.CribbageGUIManager;
import games.cribbage.CribbageGameState;
import games.cribbage.CribbageParameters;
import games.crazyeights.CZEForwardModel;
import games.crazyeights.gui.CZEGUIManager;
import games.crazyeights.CZEGameState;
import games.crazyeights.CZEParameters;
import games.coltexpress.ColtExpressForwardModel;
import games.coltexpress.ColtExpressGameState;
import games.coltexpress.ColtExpressParameters;
import games.coltexpress.gui.ColtExpressGUIManager;
import games.connect4.Connect4ForwardModel;
import games.connect4.Connect4GameParameters;
import games.connect4.Connect4GameState;
import games.connect4.gui.Connect4GUIManager;
import games.descent2e.DescentForwardModel;
import games.descent2e.DescentGameState;
import games.descent2e.DescentParameters;
import games.descent2e.gui.DescentGUI;
import games.diamant.DiamantForwardModel;
import games.diamant.DiamantGameState;
import games.diamant.DiamantParameters;
import games.diamant.gui.DiamantGUIManager;
import games.hareandtortoise.HareAndTortoiseForwardModel;
import games.hareandtortoise.HareAndTortoiseGameState;
import games.hareandtortoise.HareAndTortoiseParameters;
import games.hareandtortoise.gui.HareAndTortoiseGUIManager;
import games.risk.RiskForwardModel;
import games.risk.RiskGameState;
import games.risk.RiskParameters;
import games.risk.gui.RiskGUIManager;
import games.diplomacy.DiplomacyForwardModel;
import games.diplomacy.DiplomacyGameState;
import games.diplomacy.DiplomacyParameters;
import games.diplomacy.gui.DiplomacyGUIManager;
import games.monopoly.MonopolyForwardModel;
import games.monopoly.MonopolyGameState;
import games.monopoly.MonopolyParameters;
import games.monopoly.gui.MonopolyGUIManager;
import games.lawnandorder.LawnAndOrderForwardModel;
import games.lawnandorder.LawnAndOrderGameState;
import games.lawnandorder.gui.LawnAndOrderGUIManager;
import games.lawnandorder.LawnAndOrderParameters;
import games.ventlife.VentlifeForwardModel;
import games.ventlife.VentlifeGameState;
import games.ventlife.VentlifeParameters;
import games.ventlife.gui.VentlifeGUIManager;
import games.dominion.*;
import games.dominion.gui.DominionGUIManager;
import games.dotsboxes.DBForwardModel;
import games.dotsboxes.DBGUIManager;
import games.dotsboxes.DBGameState;
import games.dotsboxes.DBParameters;
import games.explodingkittens.ExplodingKittensForwardModel;
import games.explodingkittens.ExplodingKittensGameState;
import games.explodingkittens.ExplodingKittensParameters;
import games.explodingkittens.gui.ExplodingKittensGUIManager;
import games.fokus.FokusForwardModel;
import games.fokus.FokusGameState;
import games.fokus.FokusParameters;
import games.fokus.gui.FokusGUIManager;
import games.gofish.GoFishForwardModel;
import games.gofish.GoFishGameState;
import games.gofish.GoFishParameters;
import games.gofish.gui.GoFishGUIManager;
import games.hanabi.HanabiForwardModel;
import games.hanabi.HanabiGameState;
import games.hanabi.HanabiParameters;
import games.hanabi.gui.HanabiGUIManager;
import games.hearts.HeartsForwardModel;
import games.hearts.HeartsGameState;
import games.hearts.HeartsParameters;
import games.hearts.gui.HeartsGUIManager;
import games.lexyz.LexyzForwardModel;
import games.lexyz.LexyzGameState;
import games.lexyz.LexyzParameters;
import games.lexyz.gui.LexyzGUIManager;
import games.loveletter.LoveLetterForwardModel;
import games.loveletter.LoveLetterGameState;
import games.loveletter.LoveLetterParameters;
import games.loveletter.gui.LoveLetterGUIManager;
import games.mastermind.MMForwardModel;
import games.mastermind.MMGameState;
import games.mastermind.MMParameters;
import games.monopolydeal.gui.MonopolyDealGUIManager;
import games.mastermind.gui.MMGUIManager;
import games.pandemic.PandemicForwardModel;
import games.pandemic.PandemicGameState;
import games.pandemic.PandemicParameters;
import games.pandemic.gui.PandemicGUIManager;
import games.pentegrammai.PenteForwardModel;
import games.pentegrammai.PenteGUIManager;
import games.pentegrammai.PenteGameState;
import games.pentegrammai.PenteParameters;
import games.poker.PokerForwardModel;
import games.poker.PokerGameParameters;
import games.poker.PokerGameState;
import games.poker.gui.PokerGUIManager;
import games.puertorico.PuertoRicoForwardModel;
import games.puertorico.PuertoRicoGameState;
import games.puertorico.PuertoRicoParameters;
import games.puertorico.gui.PuertoRicoGUI;
import games.powergrid.PowerGridForwardModel;
import games.powergrid.PowerGridGameState;
import games.powergrid.PowerGridParameters;
import games.powergrid.gui.PowerGridGUI;
import games.resistance.ResForwardModel;
import games.resistance.ResGameState;
import games.resistance.ResParameters;
import games.resistance.gui.ResGUIManager;
import games.seasaltpaper.SeaSaltPaperForwardModel;
import games.seasaltpaper.SeaSaltPaperGameState;
import games.seasaltpaper.SeaSaltPaperParameters;
import games.seasaltpaper.gui.SSPGUIManager;
import games.root.RootForwardModel;
import games.root.RootGameState;
import games.root.RootParameters;
import games.root.gui.RootGUIManager;
import games.pitch.PitchForwardModel;
import games.pitch.PitchGameState;
import games.pitch.PitchParameters;
import games.pitch.gui.PitchGUIManager;
import games.president.PresidentForwardModel;
import games.president.PresidentGameState;
import games.president.PresidentParameters;
import games.president.gui.PresidentGUIManager;
import games.rummikub.RummikubForwardModel;
import games.rummikub.RummikubGameState;
import games.rummikub.RummikubParameters;
import games.rummikub.gui.RummikubGUIManager;
import games.rummy.RummyForwardModel;
import games.rummy.RummyGameState;
import games.rummy.RummyParameters;
import games.rummy.gui.RummyGUIManager;
import games.saboteur.SaboteurForwardModel;
import games.saboteur.SaboteurGameParameters;
import games.saboteur.SaboteurGameState;
import games.saboteur.gui.SaboteurGUIManager;
import games.spades.SpadesForwardModel;
import games.spades.SpadesGameState;
import games.spades.SpadesParameters;
import games.spades.gui.SpadesGUIManager;
import games.stratego.StrategoForwardModel;
import games.stratego.StrategoGameState;
import games.stratego.StrategoParams;
import games.stratego.gui.StrategoGUIManager;
import games.sushigo.SGForwardModel;
import games.sushigo.SGGameState;
import games.sushigo.SGParameters;
import games.sushigo.gui.SGGUIManager;
import games.terraformingmars.TMForwardModel;
import games.terraformingmars.TMGameParameters;
import games.terraformingmars.TMGameState;
import games.terraformingmars.gui.TMGUI;
import games.tictactoe.TicTacToeForwardModel;
import games.tictactoe.TicTacToeGameParameters;
import games.tictactoe.TicTacToeGameState;
import games.tictactoe.gui.TicTacToeGUIManager;
import games.toads.ToadForwardModel;
import games.toads.gui.ToadGUIManager;
import games.toads.ToadGameState;
import games.toads.ToadParameters;
import games.uno.UnoForwardModel;
import games.uno.UnoGameParameters;
import games.uno.UnoGameState;
import games.uno.gui.UnoGUIManager;
import games.virus.VirusForwardModel;
import games.virus.VirusGameParameters;
import games.virus.VirusGameState;
import games.wonders7.Wonders7ForwardModel;
import games.wonders7.Wonders7GameParameters;
import games.wonders7.Wonders7GameState;
import games.wonders7.gui.Wonders7GUI;
import gametemplate.GTForwardModel;
import gametemplate.GTGUIManager;
import gametemplate.GTGameState;
import gametemplate.GTParameters;
import games.pickomino.PickominoForwardModel;
import games.pickomino.PickominoGUIManager;
import games.pickomino.PickominoGameState;
import games.pickomino.PickominoParameters;
import games.perudo.PerudoForwardModel;
import games.perudo.gui.PerudoGUIManager;
import games.perudo.PerudoGameState;
import games.perudo.PerudoParameters;
import gui.AbstractGUIManager;
import gui.GamePanel;
import llm.DocumentSummariser;
import org.apache.commons.lang3.reflect.ConstructorUtils;
import players.human.ActionController;
import players.human.HumanGUIPlayer;

import java.io.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.*;

import static core.CoreConstants.*;
import static games.GameType.Category.*;
import static games.GameType.Mechanic.*;

import games.monopolydeal.*;

/**
 * Encapsulates all games available in the framework, with minimum and maximum number of players as per game rules.
 * All games further include a list of categories and mechanics, which can be used to filter the game collection.
 * Additionally: classes where the game state, forward model, parameters and GUI manager (optional, can be null) are implemented,
 * and path to where JSON data for the game is stored (optional).
 */
public enum GameType {

    /**
     * Game template example, see template in package {@link gametemplate}
     */
    GameTemplate(1, 8, null, null, GTGameState.class, GTForwardModel.class, GTParameters.class, GTGUIManager.class),
    /**
     * Each game in the framework corresponds to a enum value here, giving minimum players, maximum players,
     * a list of categories the game belongs to, and a list of mechanics the game uses.
     * Add here all games implemented.
     */
    Pandemic(2, 4,
            Arrays.asList(Strategy, Medical),
            Arrays.asList(ActionPoints, Cooperative, HandManagement, PointToPointMovement, SetCollection, Trading, VariablePlayerPowers),
            PandemicGameState.class, PandemicForwardModel.class, PandemicParameters.class, PandemicGUIManager.class,
            "data/pandemic/"),
    TicTacToe(2, 2,
            Arrays.asList(Simple, Abstract),
            Collections.singletonList(PatternBuilding),
            TicTacToeGameState.class, TicTacToeForwardModel.class, TicTacToeGameParameters.class, TicTacToeGUIManager.class),
    Connect4(2, 2,
            Arrays.asList(Simple, Abstract),
            Collections.singletonList(PatternBuilding),
            Connect4GameState.class, Connect4ForwardModel.class, Connect4GameParameters.class, Connect4GUIManager.class),
    ExplodingKittens(2, 5,
            Arrays.asList(Strategy, Animals, Cards, ComicBook, Humour),
            Arrays.asList(HandManagement, HotPotato, PlayerElimination, PushYourLuck, SetCollection, TakeThat),
            ExplodingKittensGameState.class, ExplodingKittensForwardModel.class, ExplodingKittensParameters.class, ExplodingKittensGUIManager.class),
    GoFish(2, 6,
            Arrays.asList(Cards, Simple),
            Arrays.asList(HandManagement, SetCollection, TakeThat),
            GoFishGameState.class,
            GoFishForwardModel.class,
            GoFishParameters.class,
            GoFishGUIManager.class),
    LoveLetter(2, 4,
            Arrays.asList(Cards, Deduction, Renaissance),
            Arrays.asList(HandManagement, PlayerElimination),
            LoveLetterGameState.class, LoveLetterForwardModel.class, LoveLetterParameters.class, LoveLetterGUIManager.class),
    SeaSaltPaper(2, 4,
            Arrays.asList(Cards, Deduction),
            Arrays.asList(HandManagement, SetCollection),
            SeaSaltPaperGameState.class, SeaSaltPaperForwardModel.class, SeaSaltPaperParameters.class, SSPGUIManager.class),
    Uno(2, 10,
            Arrays.asList(Cards, ComicBook, Number, MoviesTVRadio),
            Arrays.asList(HandManagement, LoseATurn, TakeThat),
            UnoGameState.class, UnoForwardModel.class, UnoGameParameters.class, UnoGUIManager.class),
    CrazyEights(2, 8,
            Arrays.asList(Cards, Simple),
            Arrays.asList(HandManagement, TakeThat, MultiUseCards, SuddenDeathEnding),
            CZEGameState.class, CZEForwardModel.class, CZEParameters.class, CZEGUIManager.class),
    Virus(2, 6,
            Arrays.asList(Cards, Medical),
            Arrays.asList(CardDrafting, SetCollection, TakeThat),
            VirusGameState.class, VirusForwardModel.class, VirusGameParameters.class, null),
    ColtExpress(2,
            6,
            Arrays.asList(Strategy, AmericanWest, Fighting, Trains),
            Arrays.asList(ActionQueue, HandManagement, Memory, ProgrammedEvent, SimultaneousActionSelection, TakeThat, VariablePlayerPowers),
            ColtExpressGameState.class, ColtExpressForwardModel.class, ColtExpressParameters.class, ColtExpressGUIManager.class),
    DotsAndBoxes(2, 6,
            Arrays.asList(Simple, Abstract, TerritoryBuilding),
            Collections.singletonList(Enclosure),
            DBGameState.class, DBForwardModel.class, DBParameters.class, DBGUIManager.class),
    Poker(2, 14,
            Arrays.asList(Cards, ComicBook, Number, MoviesTVRadio, Bluffing),
            Arrays.asList(HandManagement, LoseATurn, TakeThat),
            PokerGameState.class, PokerForwardModel.class, PokerGameParameters.class, PokerGUIManager.class),
    LeducPoker(2, 2,
            Arrays.asList(Cards, Bluffing),
            List.of(),
            LeducPokerGameState.class, LeducPokerForwardModel.class, LeducPokerParameters.class, LeducPokerGUIManager.class),
    Blackjack(1, 7,
            Arrays.asList(Cards, Economic, Simple, Banking),
            List.of(PushYourLuck),
            BlackjackGameState.class, BlackjackForwardModel.class, BlackjackParameters.class, BlackjackGUIManager.class),
    Goofspiel(2, 7,
            Arrays.asList(Cards, Bluffing, Simple),
            List.of(SimultaneousActionSelection),
            GoofspielGameState.class, GoofspielForwardModel.class, GoofspielParameters.class, GoofspielGUIManager.class),
    Diamant(2, 6,
            Arrays.asList(Adventure, Bluffing, Exploration),
            Arrays.asList(MoveThroughDeck, PushYourLuck, SimultaneousActionSelection),
            DiamantGameState.class, DiamantForwardModel.class, DiamantParameters.class, DiamantGUIManager.class),
    LawnAndOrder(2, 6,
            Arrays.asList(Cards, Humour),
            Arrays.asList(PushYourLuck, SetCollection, SimultaneousActionSelection),
            LawnAndOrderGameState.class, LawnAndOrderForwardModel.class, LawnAndOrderParameters.class, LawnAndOrderGUIManager.class),
    HareAndTortoise(3, 6,
            Arrays.asList(Animals, Strategy),
            Arrays.asList(Race, LoseATurn, MovementPoints),
            HareAndTortoiseGameState.class, HareAndTortoiseForwardModel.class, HareAndTortoiseParameters.class, HareAndTortoiseGUIManager.class),
    Ventlife(2, 4,
            Arrays.asList(Strategy, Abstract, Animals),
            Arrays.asList(TilePlacement, HexagonGrid, PatternBuilding),
            VentlifeGameState.class, VentlifeForwardModel.class, VentlifeParameters.class, VentlifeGUIManager.class),
    Risk(3, 6,
            Arrays.asList(Strategy, Wargame, TerritoryBuilding, Dice),
            Arrays.asList(DiceRolling, AreaMovement, PlayerElimination, SetCollection, HandManagement, VariableSetup),
            RiskGameState.class, RiskForwardModel.class, RiskParameters.class, RiskGUIManager.class),
    Diplomacy(7, 7,
            Arrays.asList(Strategy, Wargame, TerritoryBuilding),
            Arrays.asList(SimultaneousActionSelection, AreaMovement, AreaMajority, PlayerElimination),
            DiplomacyGameState.class, DiplomacyForwardModel.class, DiplomacyParameters.class, DiplomacyGUIManager.class),
    Monopoly(2, 8,
            Arrays.asList(Dice, Banking),
            Arrays.asList(DiceRolling, RollAndMove, Auction, PlayerElimination, SetCollection, LoseATurn),
            MonopolyGameState.class, MonopolyForwardModel.class, MonopolyParameters.class, MonopolyGUIManager.class),
    Dominion(2, 4,
            Arrays.asList(Cards, Strategy),
            Collections.singletonList(DeckManagement),
            DominionGameState.class, DominionForwardModel.class, DominionParameters.class, DominionGUIManager.class),
    DominionFG(2, 4,
            Arrays.asList(Cards, Strategy),
            Collections.singletonList(DeckManagement),
            DominionGameState.class, DominionForwardModel.class, DominionFGParameters.class, DominionGUIManager.class),
    DominionSizeDistortion(2, 4,
            Arrays.asList(Cards, Strategy),
            Collections.singletonList(DeckManagement),
            DominionGameState.class, DominionForwardModel.class, DominionSDParameters.class, DominionGUIManager.class),
    DominionImprovements(2, 4,
            Arrays.asList(Cards, Strategy),
            Collections.singletonList(DeckManagement),
            DominionGameState.class, DominionForwardModel.class, DominionIParameters.class, DominionGUIManager.class),
    Battlelore(2, 2,
            Arrays.asList(Fantasy, Miniatures, Wargame),
            Arrays.asList(Campaign, BattleCardDriven, CommandCards, DiceRolling, GridMovement, ModularBoard, VariablePlayerPowers),
            BattleloreGameState.class, BattleloreForwardModel.class, BattleloreGameParameters.class, BattleloreGUI.class,
            "data/battlelore/"),
    SushiGo(2, 5,
            Arrays.asList(Strategy, Cards),
            Arrays.asList(SetCollection, PushYourLuck, SimultaneousActionSelection),
            SGGameState.class, SGForwardModel.class, SGParameters.class, SGGUIManager.class),
    Catan(3, 4,
            Arrays.asList(Strategy, Cards, Economic),
            Arrays.asList(Memory, GridMovement, ModularBoard, Negotiation, DiceRolling, Income, HexagonGrid,
                    NetworkAndRouteBuilding, Race, RandomProduction, Trading, VariableSetup),
            CatanGameState.class, CatanForwardModel.class, CatanParameters.class, CatanGUI.class),
    TerraformingMars(1, 5,
            Arrays.asList(Economic, Environmental, Manufacturing, TerritoryBuilding, Cards, Strategy, Exploration),
            Arrays.asList(Drafting, EndGameBonus, HandManagement, HexagonGrid, Income, SetCollection, TakeThat, TilePlacement, ProgressiveTurnOrder, VariablePlayerPowers, EngineBuilding, TableauBuilding),
            TMGameState.class, TMForwardModel.class, TMGameParameters.class, TMGUI.class),
    Stratego(2, 2,
            Arrays.asList(Strategy, Bluffing, Deduction, Abstract),
            Arrays.asList(Memory, GridMovement),
            StrategoGameState.class, StrategoForwardModel.class, StrategoParams.class, StrategoGUIManager.class),
    CantStop(2, 4,
            Arrays.asList(Dice, Abstract),
            Collections.singletonList(PushYourLuck),
            CantStopGameState.class, CantStopForwardModel.class, CantStopParameters.class, CantStopGUIManager.class),
    Descent2e(2, 5,
            new ArrayList<>(),
            new ArrayList<>(),
            DescentGameState.class, DescentForwardModel.class, DescentParameters.class, DescentGUI.class),
    MonopolyDeal(2, 5,
            Arrays.asList(Strategy, Cards, Economic),
            Arrays.asList(SetCollection, HandManagement, TakeThat),
            MonopolyDealGameState.class, MonopolyDealForwardModel.class, MonopolyDealParameters.class, MonopolyDealGUIManager.class),
    Hanabi(2, 5, new ArrayList<>(), new ArrayList<>(), HanabiGameState.class, HanabiForwardModel.class, HanabiParameters.class, HanabiGUIManager.class),
    PuertoRico(3, 5,
            Arrays.asList(Strategy, Economic, Manufacturing, TerritoryBuilding),
            Arrays.asList(EndGameBonus, TilePlacement, RoleSelection, EngineBuilding, TableauBuilding),
            PuertoRicoGameState.class, PuertoRicoForwardModel.class, PuertoRicoParameters.class, PuertoRicoGUI.class),
    PowerGrid(3, 6,
            Arrays.asList(Strategy, Economic, Manufacturing, TerritoryBuilding),
            Arrays.asList(EndGameBonus, TilePlacement, EngineBuilding),
            PowerGridGameState.class, PowerGridForwardModel.class, PowerGridParameters.class, PowerGridGUI.class),
    Wonders7(3, 7,
            Arrays.asList(Strategy, Civilization, Ancient, Cards, CityBuilding, Economic),
            Arrays.asList(ClosedDrafting, HandManagement, NeighbourScope, SetCollection, SimultaneousActionSelection, VariablePlayerPowers),
            Wonders7GameState.class, Wonders7ForwardModel.class, Wonders7GameParameters.class, Wonders7GUI.class),
    Resistance(5, 10,
            Arrays.asList(Strategy, Bluffing, Deduction, Abstract),
            Arrays.asList(Memory, GridMovement),
            ResGameState.class, ResForwardModel.class, ResParameters.class, ResGUIManager.class),
    Hearts(3, 7, Arrays.asList(Cards, Number),
            Arrays.asList(HandManagement, LoseATurn, TakeThat),
            HeartsGameState.class, HeartsForwardModel.class, HeartsParameters.class, HeartsGUIManager.class),
    Agram(2, 5, Arrays.asList(Cards, Simple),
            List.of(TrickTaking),
            AgramGameState.class, AgramForwardModel.class, AgramParameters.class, AgramGUIManager.class),
    Cuckoo(4, 10, Arrays.asList(Cards, Simple),
            Arrays.asList(PlayerElimination, TakeThat),
            CuckooGameState.class, CuckooForwardModel.class, CuckooParameters.class, CuckooGUIManager.class),
    GolfSix(2, 4, Arrays.asList(Cards, Simple),
            Arrays.asList(Memory, SetCollection),
            GolfSixGameState.class, GolfSixForwardModel.class, GolfSixParameters.class, GolfSixGUIManager.class),
    Schwimmen(2, 8, List.of(Cards),
            Arrays.asList(SetCollection, PlayerElimination),
            SchwimmenGameState.class, SchwimmenForwardModel.class, SchwimmenParameters.class, SchwimmenGUIManager.class),
    Cribbage(2, 2, Arrays.asList(Cards, Number),
            Arrays.asList(HandManagement, PatternBuilding, SetCollection),
            CribbageGameState.class, CribbageForwardModel.class, CribbageParameters.class, CribbageGUIManager.class),
    ChineseCheckers(2, 6,
            Arrays.asList(Strategy, Abstract),
            List.of(GridMovement),
            CCGameState.class, CCForwardModel.class, CCParameters.class, CCGUIManager.class),
    Backgammon(2, 2,
            Arrays.asList(Strategy, Abstract),
            Arrays.asList(GridMovement, DiceRolling),
            BGGameState.class, BGForwardModel.class, BGParameters.class, BGGUIManager.class),
    XIIScripta(2, 2,
            Arrays.asList(Strategy, Abstract),
            Arrays.asList(GridMovement, DiceRolling),
            BGGameState.class, BGForwardModel.class, XIIParameters.class, XIIGUIManager.class),
    PenteGrammai(2, 2,
            Arrays.asList(Strategy, Abstract),
            Arrays.asList(GridMovement, DiceRolling),
            PenteGameState.class, PenteForwardModel.class, PenteParameters.class, PenteGUIManager.class),
    Mastermind(1, 1,
            Arrays.asList(Simple, Abstract, CodeBreaking, Deduction),
            List.of(PatternBuilding),
            MMGameState.class, MMForwardModel.class, MMParameters.class, MMGUIManager.class),
    WarOfTheToads(2, 2,
            Arrays.asList(Strategy, Abstract, Cards),
            Collections.singletonList(TrickTaking),
            ToadGameState.class, ToadForwardModel.class, ToadParameters.class, ToadGUIManager.class),
    Root(2, 4, Arrays.asList(Strategy, Wargame), Arrays.asList(ActionPoints, ActionQueue,
            ActionRetrieval, AreaMajority, AreaMovement, DiceRolling, HandManagement, MultiUseCards, Negotiation,
            PointToPointMovement, Race, SuddenDeathEnding, TakeThat, VariablePlayerPowers, VariableSetup), RootGameState.class, RootForwardModel.class, RootParameters.class, RootGUIManager.class),
    Saboteur(3, 10,
            Arrays.asList(Strategy, Abstract),
            Arrays.asList(TakeThat, VariablePlayerPowers),
            SaboteurGameState.class, SaboteurForwardModel.class, SaboteurGameParameters.class, SaboteurGUIManager.class),
    Chess(2, 2,
            Arrays.asList(Strategy, Abstract),
            Arrays.asList(GridMovement),
            ChessGameState.class, ChessForwardModel.class, ChessParameters.class, ChessGUIManager.class),
    Pickomino(2, 7, Collections.singletonList(Dice), Collections.singletonList(DiceRolling),
            PickominoGameState.class, PickominoForwardModel.class, PickominoParameters.class,
            PickominoGUIManager.class),
    Perudo(2, 6, Arrays.asList(Dice, Bluffing), List.of(),
            PerudoGameState.class, PerudoForwardModel.class, PerudoParameters.class, PerudoGUIManager.class),
    Spades(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking, HandManagement, TakeThat),
            SpadesGameState.class, SpadesForwardModel.class, SpadesParameters.class, SpadesGUIManager.class),
    Whist(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking, HandManagement),
            WhistGameState.class, WhistForwardModel.class, WhistParameters.class, WhistGUIManager.class),
    Euchre(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking, HandManagement),
            EuchreGameState.class, EuchreForwardModel.class, EuchreParameters.class, EuchreGUIManager.class),
    Klaverjassen(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking),
            KlaverjassenGameState.class, KlaverjassenForwardModel.class, KlaverjassenParameters.class, KlaverjassenGUIManager.class),
    Pitch(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking, HandManagement),
            PitchGameState.class, PitchForwardModel.class, PitchParameters.class, PitchGUIManager.class),
    Sueca(4, 4, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking),
            SuecaGameState.class, SuecaForwardModel.class, SuecaParameters.class, SuecaGUIManager.class),
    Scarto(3, 3, Arrays.asList(Cards, Strategy),
            Arrays.asList(TrickTaking, HandManagement),
            ScartoGameState.class, ScartoForwardModel.class, ScartoParameters.class, ScartoGUIManager.class),
    Scopa(2, 2, Arrays.asList(Cards, Strategy),
            Arrays.asList(HandManagement, SetCollection),
            ScopaGameState.class, ScopaForwardModel.class, ScopaParameters.class, ScopaGUIManager.class),
    President(4, 7, Arrays.asList(Cards, Simple),
            Arrays.asList(HandManagement),
            PresidentGameState.class, PresidentForwardModel.class, PresidentParameters.class, PresidentGUIManager.class),
    Skitgubbe(3, 4, Arrays.asList(Cards),
            Arrays.asList(TrickTaking),
            SkitgubbeGameState.class, SkitgubbeForwardModel.class, SkitgubbeParameters.class, SkitgubbeGUIManager.class),
    Rummy(2, 6, Arrays.asList(Cards, Simple),
            Arrays.asList(SetCollection),
            RummyGameState.class, RummyForwardModel.class, RummyParameters.class, RummyGUIManager.class),
    Rummikub(2, 4, Arrays.asList(Number, Abstract),
            Arrays.asList(SetCollection, HandManagement),
            RummikubGameState.class, RummikubForwardModel.class, RummikubParameters.class, RummikubGUIManager.class),
    Fokus(2, 4, Arrays.asList(Strategy, Abstract),
            Arrays.asList(GridMovement),
            FokusGameState.class, FokusForwardModel.class, FokusParameters.class, FokusGUIManager.class),
    Sagaland(2, 6, Arrays.asList(Fantasy, Adventure, Deduction, Dice),
            Arrays.asList(Memory, RollAndMove, PointToPointMovement, SetCollection, Race, TakeThat),
            SagalandGameState.class, SagalandForwardModel.class, SagalandParameters.class, SagalandGUIManager.class),
    ScotlandYard(2, 6, Arrays.asList(Strategy, Deduction, Bluffing),
            Arrays.asList(PointToPointMovement, Cooperative, HandManagement),
            ScotlandYardGameState.class, ScotlandYardForwardModel.class, ScotlandYardParameters.class,
            ScotlandYardGUIManager.class),
    RailwayRivals(3, 6, Arrays.asList(Trains, Strategy, Dice, Economic),
            Arrays.asList(NetworkAndRouteBuilding, DiceRolling, Race),
            RailwayRivalsGameState.class, RailwayRivalsForwardModel.class, RailwayRivalsParameters.class,
            RailwayRivalsGUIManager.class),
    Lexyz(1, 2, List.of(Simple, Abstract), List.of(TilePlacement, PatternBuilding),
            LexyzGameState.class, LexyzForwardModel.class, LexyzParameters.class, LexyzGUIManager.class);


    // Core classes where the game is defined
    final Class<? extends AbstractGameState> gameStateClass;
    final Class<? extends AbstractForwardModel> forwardModelClass;
    final Class<? extends AbstractParameters> parameterClass;
    final Class<? extends AbstractGUIManager> guiManagerClass;

    // Minimum and maximum number of players supported in this game
    private final int minPlayers, maxPlayers;

    // boardgamegeek.com topic classification of games
    private final List<Category> categories;
    private final List<Mechanic> mechanics;

    // Data paths
    private final String dataPath;

    GameType(int minPlayers, int maxPlayers, List<Category> categories, List<Mechanic> mechanics,
             Class<? extends AbstractGameState> gameStateClass, Class<? extends AbstractForwardModel> forwardModelClass,
             Class<? extends AbstractParameters> parameterClass, Class<? extends AbstractGUIManager> guiManagerClass,
             String dataPath) {
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.categories = categories;
        this.mechanics = mechanics;
        this.gameStateClass = gameStateClass;
        this.forwardModelClass = forwardModelClass;
        this.parameterClass = parameterClass;
        this.guiManagerClass = guiManagerClass;
        this.dataPath = dataPath;
    }

    GameType(int minPlayers, int maxPlayers, List<Category> categories, List<Mechanic> mechanics,
             Class<? extends AbstractGameState> gameStateClass, Class<? extends AbstractForwardModel> forwardModelClass,
             Class<? extends AbstractParameters> parameterClass, Class<? extends AbstractGUIManager> guiManagerClass) {
        this(minPlayers, maxPlayers, categories, mechanics, gameStateClass, forwardModelClass, parameterClass, guiManagerClass, null);
    }

    public String loadRulebook() {
        String pdfFilePath = "data/" + this.name().toLowerCase() + "/rulebook.pdf";
        String ruleSummaryPath = "data/" + this.name().toLowerCase() + "/ruleSummary.txt";
        // The first time we process the rulebook we create rule and strategy summaries for use
        // with LLM-created heuristics (etc.)

        File ruleSummaryFile = new File(ruleSummaryPath);
        if (ruleSummaryFile.exists()) {
            try {
                Scanner scanner = new Scanner(ruleSummaryFile);
                StringBuilder sb = new StringBuilder();
                while (scanner.hasNextLine()) {
                    sb.append(scanner.nextLine()).append("\n");
                }
                return sb.toString();
            } catch (FileNotFoundException e) {
                throw new AssertionError("File exists but could not be read: " + ruleSummaryPath);
            }
        }

        String rulesText;
        try {
            DocumentSummariser summariser = new DocumentSummariser(pdfFilePath);
            rulesText = summariser.processText("game rules and strategy", 500);
        } catch (IllegalArgumentException e) {
            throw new AssertionError("Error reading rulebook file: " + pdfFilePath, e);
        }
        // Then write this to file
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(ruleSummaryPath));
            writer.write(rulesText);
            writer.close();
        } catch (IOException e) {
            throw new AssertionError("Error writing rule summary file: " + ruleSummaryPath);
        }

        return rulesText;
    }

    // Getters
    public int getMinPlayers() {
        return minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public List<Category> getCategories() {
        return categories;
    }

    public List<Mechanic> getMechanics() {
        return mechanics;
    }

    public String getDataPath() {
        return dataPath;
    }

    public Class<? extends AbstractGameState> getGameStateClass() {
        return gameStateClass;
    }

    public Class<? extends AbstractForwardModel> getForwardModelClass() {
        return forwardModelClass;
    }

    public Class<? extends AbstractGUIManager> getGuiManagerClass() {
        return guiManagerClass;
    }

    public Class<? extends AbstractParameters> getParameterClass() {
        return parameterClass;
    }

    public AbstractGameState createGameState(AbstractParameters params, int nPlayers) {
        if (gameStateClass == null) throw new AssertionError("No game state class declared for the game: " + this);
        try {
            Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(gameStateClass, AbstractParameters.class, Integer.class);
            return (AbstractGameState) constructorGS.newInstance(params, nPlayers);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    public AbstractForwardModel createForwardModel(AbstractParameters params, int nPlayers) {
        if (forwardModelClass == null)
            throw new AssertionError("No forward model class declared for the game: " + this);
        try {
            if (forwardModelClass.getSuperclass() == AbstractRuleBasedForwardModel.class) {
                Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(forwardModelClass, AbstractParameters.class, Integer.class);
                return (AbstractForwardModel) constructorGS.newInstance(params, nPlayers);
            } else {
                Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(forwardModelClass);
                return (AbstractForwardModel) constructorGS.newInstance();
            }
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    public AbstractParameters createParameters(long seed) {
        if (parameterClass == null) throw new AssertionError("No parameter class declared for the game: " + this);
        try {
            if (dataPath != null) {
                Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(parameterClass, String.class, Long.class);
                if (constructorGS == null) {
                    constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(parameterClass, String.class);
                    return (AbstractParameters) constructorGS.newInstance(dataPath);
                }
                return (AbstractParameters) constructorGS.newInstance(dataPath, seed);
            } else {
                Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(parameterClass, Long.class);
                if (constructorGS == null) {
                    constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(parameterClass);
                    return (AbstractParameters) constructorGS.newInstance();
                }
                return (AbstractParameters) constructorGS.newInstance(seed);
            }
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    /**
     * Creates a graphical user interface for the given game type. Add here all games with a GUI available.
     *
     * @param game - game to create a GUI for.
     * @param ac   - ActionController object allowing for user interaction with the GUI.
     * @return - GUI for the given game type.
     */
    public AbstractGUIManager createGUIManager(GamePanel parent, Game game, ActionController ac) {
        if (guiManagerClass == null) throw new AssertionError("No GUI manager class declared for the game: " + this);

        // Find ID of human player, if any (-1 if none)
        Set<Integer> human = new HashSet<>();
        if (game != null && game.getPlayers() != null) {
            for (int i = 0; i < game.getPlayers().size(); i++) {
                if (game.getPlayers().get(i) instanceof HumanGUIPlayer) {
                    human.add(i);
                }
            }
        }

        try {
            Constructor<?> constructorGS = ConstructorUtils.getMatchingAccessibleConstructor(guiManagerClass, GamePanel.class, Game.class, ActionController.class, Set.class);
            return (AbstractGUIManager) constructorGS.newInstance(parent, game, ac, human);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Creates an instance of the given game type with nPlayers number of players and random seed.
     *
     * @param nPlayers - number of players taking part in the game, used for initialisation.
     * @param seed     - seed for this game.
     * @param params   - Parameters to use for the game. If not specified then we use the default.
     * @return - instance of Game object
     */
    public Game createGameInstance(int nPlayers, long seed, AbstractParameters params) {
        if (nPlayers < minPlayers || nPlayers > maxPlayers) {
            throw new IllegalArgumentException("Unsupported number of players: " + nPlayers
                    + ". Should be in range [" + minPlayers + "," + maxPlayers + "].");
        }
        if (params == null) {
            params = createParameters(seed);
        } else {
            params.setRandomSeed(seed);
        }

        return new Game(this, createForwardModel(params, nPlayers), createGameState(params, nPlayers));
    }

    public Game createGameInstance(int nPlayers) {
        return createGameInstance(nPlayers, System.currentTimeMillis(), createParameters(System.currentTimeMillis()));
    }

    public Game createGameInstance(int nPlayers, long seed) {
        return createGameInstance(nPlayers, seed, createParameters(seed));
    }

    public Game createGameInstance(int nPlayers, AbstractParameters gameParams) {
        if (gameParams == null) {
            return createGameInstance(nPlayers, System.currentTimeMillis(), null);
        } else {
            return createGameInstance(nPlayers, gameParams.getRandomSeed(), gameParams);
        }
    }

    @Override
    public String toString() {
        boolean gui = guiManagerClass != null;
        boolean fm = forwardModelClass != null;
        boolean gs = gameStateClass != null;
        boolean params = parameterClass != null;
        return ANSI_GREEN + this.name() + ANSI_RESET + " {" +
                "\n\tminPlayers = " + minPlayers +
                "\n\tmaxPlayers = " + maxPlayers +
                "\n\tcategories = " + categories +
                "\n\tmechanics = " + mechanics +
                (gs ? ANSI_BLUE : ANSI_RED) + "\n\tGS = " + gs + ANSI_RESET +
                (fm ? ANSI_BLUE : ANSI_RED) + "\n\tFM = " + fm + ANSI_RESET +
                (params ? ANSI_BLUE : ANSI_RED) + "\n\tParams = " + params + ANSI_RESET +
                (gui ? ANSI_BLUE : ANSI_RED) + "\n\tGUI = " + gui + ANSI_RESET +
                "\n}\n";
    }

    public static void main(String[] args) {
        System.out.println("Games available in the framework: \n");
        for (GameType gt : GameType.values()) {
            System.out.println(gt.toString());
        }
    }

    @SuppressWarnings("unused")
    public enum Category {
        Strategy,
        Simple,
        Abstract,
        Animals,
        Cards,
        ComicBook,
        Dice,
        Humour,
        Medical,
        Deduction,
        Renaissance,
        MoviesTVRadio,
        Number,
        AmericanWest,
        Fighting,
        Trains,
        CityBuilding,
        Medieval,
        TerritoryBuilding,
        Adventure,
        Exploration,
        Fantasy,
        Miniatures,
        Bluffing,
        Economic,
        Environmental,
        Manufacturing,
        Wargame, Civilization, Ancient, CodeBreaking, Banking;

        /**
         * @return a list of all games within this category.
         */
        public List<GameType> getAllGames() {
            ArrayList<GameType> games = new ArrayList<>();
            for (GameType gt : GameType.values()) {
                if (gt.getCategories().contains(this)) {
                    games.add(gt);
                }
            }
            return games;
        }

        /**
         * @return a list of all games that are NOT within this category.
         */
        public List<GameType> getAllGamesExcluding() {
            ArrayList<GameType> games = new ArrayList<>();
            for (GameType gt : GameType.values()) {
                if (!gt.getCategories().contains(this)) {
                    games.add(gt);
                }
            }
            return games;
        }
    }

    @SuppressWarnings("unused")
    public enum Mechanic {
        Cooperative,
        ActionPoints,
        HandManagement,
        PointToPointMovement,
        SetCollection,
        Trading,
        VariablePlayerPowers,
        HotPotato,
        PlayerElimination,
        PushYourLuck,
        TakeThat,
        LoseATurn,
        CardDrafting,
        ActionQueue,
        Memory,
        SimultaneousActionSelection,
        ProgrammedEvent,
        Influence,
        MapAddition,
        TilePlacement,
        PatternBuilding,
        GameMaster,
        DiceRolling,
        GridMovement,
        WorkerPlacement,
        EngineBuilding,
        LineOfSight,
        ModularBoard,
        MovementPoints,
        MultipleMaps,
        Campaign,
        Enclosure,
        DeckManagement,
        Drafting,
        EndGameBonus,
        HexagonGrid,
        Income,
        ProgressiveTurnOrder,
        TableauBuilding,
        BattleCardDriven,
        CommandCards,
        MoveThroughDeck,
        TrickTaking,
        RoleSelection, ClosedDrafting, NeighbourScope, ActionRetrieval, AreaMajority, AreaMovement, Race, SuddenDeathEnding, MultiUseCards, Negotiation, VariableSetup, NetworkAndRouteBuilding, RandomProduction, Auction, RollAndMove;

        /**
         * @return a list of all games using this mechanic.
         */
        public List<GameType> getAllGames() {
            ArrayList<GameType> games = new ArrayList<>();
            for (GameType gt : GameType.values()) {
                if (gt.getMechanics().contains(this)) {
                    games.add(gt);
                }
            }
            return games;
        }

        /**
         * @return a list of all games that do NOT use this mechanic.
         */
        public List<GameType> getAllGamesExcluding() {
            ArrayList<GameType> games = new ArrayList<>();
            for (GameType gt : GameType.values()) {
                if (!gt.getMechanics().contains(this)) {
                    games.add(gt);
                }
            }
            return games;
        }
    }
}
