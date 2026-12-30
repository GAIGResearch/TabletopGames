package players.mcts;

import core.actions.AbstractAction;

import javax.swing.*;
import java.util.*;

public class ActionStats {
    // Total value of this node
    public double[] totValue;
    public double[] squaredTotValue;
    // Number of visits
    public int nVisits;
    public int validVisits;

    public ActionStats(int nPlayers) {
        totValue = new double[nPlayers];
        squaredTotValue = new double[nPlayers];
        nVisits = 0;
    }

    public void update(double[] results) {
        for (int i = 0; i < results.length; i++) {
            totValue[i] += results[i];
            squaredTotValue[i] += results[i] * results[i];
        }
        nVisits++;
    }

    public double valueOf(int player) {
        if (nVisits == 0) return 0.0;
        return totValue[player] / nVisits;
    }

    /**
     * @return the variance of the results for the player, or 0 if there have been no visits
     */
    public double varianceOf(int player) {
        if (nVisits == 0) return 0.0;
        double mean = valueOf(player);
        return Math.max(0.0, squaredTotValue[player] / nVisits - mean * mean);
    }

    public ActionStats copy() {
        ActionStats newStats = new ActionStats(totValue.length);
        newStats.nVisits = nVisits;
        newStats.validVisits = validVisits;
        System.arraycopy(totValue, 0, newStats.totValue, 0, totValue.length);
        System.arraycopy(squaredTotValue, 0, newStats.squaredTotValue, 0, squaredTotValue.length);
        return newStats;
    }

}
