package software.daveturner.gametime.sim;

/**
 * Reversals for the harness (#054 H): a team's swap of A out for B followed by B out for A within
 * {@link GameData#REVERSAL_WINDOW_SECONDS} of game clock, counted where the second swap falls, and
 * the team-seconds of game clock each side is counted over.
 */
public record SwapReversals(
    long late, long elsewhere, double lateTeamSeconds, double elsewhereTeamSeconds) {

  public static final SwapReversals NONE = new SwapReversals(0, 0, 0.0, 0.0);

  public SwapReversals plus(SwapReversals o) {
    return new SwapReversals(
        late + o.late,
        elsewhere + o.elsewhere,
        lateTeamSeconds + o.lateTeamSeconds,
        elsewhereTeamSeconds + o.elsewhereTeamSeconds);
  }
}
