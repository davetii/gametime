package software.daveturner.gametime.sim;

/**
 * What sent a shooter to the line, carried as the FREE_THROW outcome suffix (#029 D).
 * ⚠ A new award site needs its own value: the harness reads FT source off this suffix.
 */
public enum FreeThrowSource {

  /** A shooting foul that STOPPED the shot — the pre-shot foul branch (§3.2). */
  SHOOTING("SHOOTING"),
  /** A bonus (penalty) trip from a rebounding foul once in the penalty (§3.10). */
  BONUS("BONUS"),
  /** The bonus free throw riding a made basket (§3.11 — always exactly one). */
  AND_ONE("AND_ONE"),
  /** #032 G: nobody was fouled, so the best shooter shoots. */
  TECHNICAL("TECHNICAL"),
  /** #034 C/E: replaces the underlying award; the grade rides the FOUL event, not this. */
  FLAGRANT("FLAGRANT");

  private final String suffix;

  FreeThrowSource(String suffix) {
    this.suffix = suffix;
  }

  /** MADE_/MISSED_ prefix first, so the prefix reads keep working (#029 D). */
  public String outcome(boolean made) {
    return (made ? "MADE_" : "MISSED_") + suffix;
  }
}
