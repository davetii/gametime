package software.daveturner.gametime.sim;

public class SimResult {

    private final String gameId;
    private final String homeTeamId;
    private final String awayTeamId;
    private final int homeScore;
    private final int awayScore;
    private final int periods;
    private final int totalEvents;
    // On-floor energy and fatigue factor summed per player per possession, for the harness (#051 J).
    private final double onFloorEnergySum;
    private final double onFloorFatigueFactorSum;
    private final long onFloorSamples;
    private final SubstitutionMix substitutionMix;
    private final SwapReversals swapReversals;

    public SimResult(String gameId, String homeTeamId, String awayTeamId,
                     int homeScore, int awayScore, int periods, int totalEvents,
                     double onFloorEnergySum, double onFloorFatigueFactorSum, long onFloorSamples,
                     SubstitutionMix substitutionMix, SwapReversals swapReversals) {
        this.gameId = gameId;
        this.homeTeamId = homeTeamId;
        this.awayTeamId = awayTeamId;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.periods = periods;
        this.totalEvents = totalEvents;
        this.onFloorEnergySum = onFloorEnergySum;
        this.onFloorFatigueFactorSum = onFloorFatigueFactorSum;
        this.onFloorSamples = onFloorSamples;
        this.substitutionMix = substitutionMix;
        this.swapReversals = swapReversals;
    }

    public String getGameId() { return gameId; }
    public String getHomeTeamId() { return homeTeamId; }
    public String getAwayTeamId() { return awayTeamId; }
    public int getHomeScore() { return homeScore; }
    public int getAwayScore() { return awayScore; }
    public int getPeriods() { return periods; }
    public int getTotalEvents() { return totalEvents; }
    public double getOnFloorEnergySum() { return onFloorEnergySum; }
    public double getOnFloorFatigueFactorSum() { return onFloorFatigueFactorSum; }
    public long getOnFloorSamples() { return onFloorSamples; }
    public SubstitutionMix getSubstitutionMix() { return substitutionMix; }
    public SwapReversals getSwapReversals() { return swapReversals; }
}
