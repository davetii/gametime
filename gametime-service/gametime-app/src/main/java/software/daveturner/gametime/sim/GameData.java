package software.daveturner.gametime.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.daveturner.gametime.entity.PlayType;

public class GameData {

  // #032 D/E · lives here because isInBonus must recognise it
  public static final String TECHNICAL_FOUL_OUTCOME = "TECHNICAL_FOUL";

  private final List<EventRecord> events = new ArrayList<>();
  private int homeScore;
  private int awayScore;
  private int periods;
  private int homePossessions;
  private int awayPossessions;
  private String homeTeamId;
  private String awayTeamId;
  // On-floor energy and fatigue factor, summed per player per possession (#051 J).
  private double onFloorEnergySum;
  private double onFloorFatigueFactorSum;
  private long onFloorSamples;
  private SubstitutionMix substitutionMix = SubstitutionMix.NONE;

  /** A swap undone within this much game clock is a reversal (#054 H). */
  public static final double REVERSAL_WINDOW_SECONDS = 60.0;

  private SwapReversals swapReversals = SwapReversals.NONE;
  private final Map<String, List<TimedSwap>> recentSwaps = new HashMap<>();
  private LateMargins lateMargins = LateMargins.NONE;

  private record TimedSwap(PlayerGameState out, PlayerGameState in, double clock) {}

  public void addEvent(
      String offTeamId,
      String defTeamId,
      int period,
      int sequence,
      PlayType playType,
      String outcome,
      String primaryPlayerId) {
    addEvent(offTeamId, defTeamId, period, sequence, playType, outcome, primaryPlayerId, null);
  }

  public void addEvent(
      String offTeamId,
      String defTeamId,
      int period,
      int sequence,
      PlayType playType,
      String outcome,
      String primaryPlayerId,
      String assistPlayerId) {
    addEvent(
        offTeamId,
        defTeamId,
        period,
        sequence,
        playType,
        outcome,
        primaryPlayerId,
        assistPlayerId,
        null);
  }

  // #028 D: committingTeamId, set on FOUL events only
  public void addEvent(
      String offTeamId,
      String defTeamId,
      int period,
      int sequence,
      PlayType playType,
      String outcome,
      String primaryPlayerId,
      String assistPlayerId,
      String committingTeamId) {
    addEvent(
        offTeamId,
        defTeamId,
        period,
        sequence,
        playType,
        outcome,
        primaryPlayerId,
        assistPlayerId,
        committingTeamId,
        null);
  }

  // #041 A/D: opponentPlayerId is always on the opposite team, never a teammate
  public void addEvent(
      String offTeamId,
      String defTeamId,
      int period,
      int sequence,
      PlayType playType,
      String outcome,
      String primaryPlayerId,
      String assistPlayerId,
      String committingTeamId,
      String opponentPlayerId) {
    events.add(
        new EventRecord(
            offTeamId,
            defTeamId,
            period,
            sequence,
            playType,
            outcome,
            primaryPlayerId,
            assistPlayerId,
            committingTeamId,
            opponentPlayerId));
  }

  public void addScore(String teamId, int points) {
    if (teamId.equals(homeTeamId)) {
      homeScore += points;
    } else {
      awayScore += points;
    }
  }

  public void addPossession(String teamId) {
    if (teamId.equals(homeTeamId)) {
      homePossessions++;
    } else {
      awayPossessions++;
    }
  }

  /** Adds one possession's on-floor five to the energy tally (#051 J). */
  public void addOnFloorEnergy(List<PlayerGameState> onFloor) {
    for (PlayerGameState p : onFloor) {
      onFloorEnergySum += p.getCurrentEnergy();
      onFloorFatigueFactorSum += p.fatigueFactor();
      onFloorSamples++;
    }
  }

  // A team-step's subs for the mix tally (#052 G), sub moments (#053 F), reversals, clock (#054 H)
  void addSwaps(
      String teamId,
      List<RotationState.Swap> swaps,
      boolean closing,
      double clock,
      double stepSeconds) {
    addReversals(teamId, swaps, closing, clock, stepSeconds);
    long fallbacks = swaps.stream().filter(RotationState.Swap::fallback).count();
    long crossGroup = swaps.stream().filter(s -> !s.out().sharesGroupWith(s.in())).count();
    long moment = swaps.isEmpty() ? 0 : 1;
    substitutionMix =
        substitutionMix.plus(
            new SubstitutionMix(
                swaps.size(),
                fallbacks,
                crossGroup,
                0,
                0,
                0,
                moment,
                swaps.size() >= 2 ? swaps.size() : 0,
                0,
                closing ? moment : 0));
  }

  // A team's five after the step's subs, for the floor-mix tally (#052 G, #053 F)
  void addLineup(List<PlayerGameState> onFloor, boolean closing) {
    boolean guard = onFloor.stream().anyMatch(p -> p.isIn(PositionGroup.GUARDS));
    boolean big = onFloor.stream().anyMatch(p -> p.isIn(PositionGroup.BIGS));
    substitutionMix =
        substitutionMix.plus(
            new SubstitutionMix(0, 0, 0, 1, guard ? 0 : 1, big ? 0 : 1, 0, 0, closing ? 1 : 0, 0));
  }

  public SubstitutionMix getSubstitutionMix() {
    return substitutionMix;
  }

  public SwapReversals getSwapReversals() {
    return swapReversals;
  }

  /** Adds one closing-window step's margin, read before its draws, to the late tally (#055 F). */
  void addClosingMargin(int homeMargin) {
    lateMargins = lateMargins.plus(LateMargins.of(homeMargin));
  }

  public LateMargins getLateMargins() {
    return lateMargins;
  }

  private void addReversals(
      String teamId,
      List<RotationState.Swap> swaps,
      boolean closing,
      double clock,
      double stepSeconds) {
    List<TimedSwap> recent = recentSwaps.computeIfAbsent(teamId, k -> new ArrayList<>());
    recent.removeIf(t -> clock - t.clock() > REVERSAL_WINDOW_SECONDS + 1e-9);
    long reversals = 0;
    for (RotationState.Swap swap : swaps) {
      if (recent.stream()
          .anyMatch(
              t -> Objects.equals(t.out(), swap.in()) && Objects.equals(t.in(), swap.out()))) {
        reversals++;
      }
    }
    for (RotationState.Swap swap : swaps) {
      recent.add(new TimedSwap(swap.out(), swap.in(), clock));
    }
    swapReversals =
        swapReversals.plus(
            closing
                ? new SwapReversals(reversals, 0, stepSeconds, 0.0)
                : new SwapReversals(0, reversals, 0.0, stepSeconds));
  }

  public double getOnFloorEnergySum() {
    return onFloorEnergySum;
  }

  public double getOnFloorFatigueFactorSum() {
    return onFloorFatigueFactorSum;
  }

  public long getOnFloorSamples() {
    return onFloorSamples;
  }

  public int getHomePossessions() {
    return homePossessions;
  }

  public int getAwayPossessions() {
    return awayPossessions;
  }

  public List<EventRecord> getEvents() {
    return events;
  }

  // #028 A1 · ⚠ emit-then-count; every new foul type must decide in countsTowardBonus
  public boolean isInBonus(String teamId, int period, SimConfig config) {
    return periodFoulCount(teamId, period) >= config.bonusFoulsPerPeriod();
  }

  // Personal fouls only (#032 E); the harness reads it too
  public int periodFoulCount(String teamId, int period) {
    int count = 0;
    for (EventRecord e : events) {
      if (e.playType() == PlayType.FOUL
          && e.period() == period
          && teamId.equals(e.committingTeamId())
          && countsTowardBonus(e)) {
        count++;
      }
    }
    return count;
  }

  // #032 E: everything but a technical
  private static boolean countsTowardBonus(EventRecord e) {
    return !TECHNICAL_FOUL_OUTCOME.equals(e.outcome());
  }

  public int getHomeScore() {
    return homeScore;
  }

  public int getAwayScore() {
    return awayScore;
  }

  public int getPeriods() {
    return periods;
  }

  public void setPeriods(int periods) {
    this.periods = periods;
  }

  public String getHomeTeamId() {
    return homeTeamId;
  }

  public void setHomeTeamId(String homeTeamId) {
    this.homeTeamId = homeTeamId;
  }

  public String getAwayTeamId() {
    return awayTeamId;
  }

  public void setAwayTeamId(String awayTeamId) {
    this.awayTeamId = awayTeamId;
  }

  // #028 D · #041 A (game-events.md)
  public record EventRecord(
      String offTeamId,
      String defTeamId,
      int period,
      int sequence,
      PlayType playType,
      String outcome,
      String primaryPlayerId,
      String assistPlayerId,
      String committingTeamId,
      String opponentPlayerId) {}
}
