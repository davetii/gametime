package software.daveturner.gametime.sim;

import software.daveturner.gametime.model.Coach;

/**
 * A coach's avg-10 multipliers (#022 A, #023 D), computed once per team; no coach is ×1.0.
 */
public final class CoachModifiers {

  private final double paceMultiplier;
  private final double shotMixLean;
  private final double defensivePressure;
  private final double rotationDepthFactor;
  private final double subAggressivenessFactor;
  private final double matchupAggressivenessFactor;

  private CoachModifiers(
      double paceMultiplier,
      double shotMixLean,
      double defensivePressure,
      double rotationDepthFactor,
      double subAggressivenessFactor,
      double matchupAggressivenessFactor) {
    this.paceMultiplier = paceMultiplier;
    this.shotMixLean = shotMixLean;
    this.defensivePressure = defensivePressure;
    this.rotationDepthFactor = rotationDepthFactor;
    this.subAggressivenessFactor = subAggressivenessFactor;
    this.matchupAggressivenessFactor = matchupAggressivenessFactor;
  }

  // A null coach or attribute is league average (×1.0)
  public static CoachModifiers from(Coach coach, SimConfig config) {
    if (coach == null) {
      return neutral();
    }
    return new CoachModifiers(
        config.coachModifier(coach.getPace()),
        config.coachModifier(coach.getOffensiveScheme()),
        config.coachModifier(coach.getDefensiveScheme()),
        config.rotationModifier(coach.getRotationDepth()),
        config.rotationModifier(coach.getSubstitutionAggressiveness()),
        config.coachModifier(coach.getMatchupAggressiveness()));
  }

  /** Neutral modifiers (all ×1.0) — for tests and coach-less simulation. */
  public static CoachModifiers neutral() {
    return new CoachModifiers(1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
  }

  /** Scales the team's possession count (#022 A). */
  public double paceMultiplier() {
    return paceMultiplier;
  }

  /** THREE × lean, PERIMETER ÷ lean, in ShotSelector (#040 D). */
  public double shotMixLean() {
    return shotMixLean;
  }

  /** Turnover and foul forcing when defending; above 1.0 is more aggressive. */
  public double defensivePressure() {
    return defensivePressure;
  }

  /** #023 D: how far down the bench queue subs draw; above 1.0 is deeper. */
  public double rotationDepthFactor() {
    return rotationDepthFactor;
  }

  /** #023 D: above 1.0 pulls tired players earlier. */
  public double subAggressivenessFactor() {
    return subAggressivenessFactor;
  }

  /** Scales the late defensive-swap chance (#054 B); above 1.0 swaps more readily. */
  public double matchupAggressivenessFactor() {
    return matchupAggressivenessFactor;
  }
}
