package software.daveturner.gametime.sim;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.validation.annotation.Validated;

/** All simulation constants (#021). Targets: docs/calibration.md; traps: docs/engine-traps.md. */
@ConfigurationProperties(prefix = "sim")
@Validated
public class SimConfig {

  // 32 public static final = a rule or the model's shape. 67 private final = a tunable, valued
  // only in application-baseline.properties (#035). ⚠ No initializers, no static aliases.

  // --- Possession count (Decision B) ---
  private final int defaultPossessionsPerPeriod;
  public static final int PERIODS = 4;
  private final int otPossessionsPerPeriod;

  // --- Probability sensitivity (Decision C, #055 A) ---
  /** The make contest's slope per 10 skill points. */
  public static final double SHOT_SENSITIVITY = 0.068;

  /** The turnover, off-rebound and no-basket-foul contests' slope per 10 skill points. */
  public static final double SENSITIVITY = 0.0365;

  public static final double PROB_FLOOR = 0.02;
  public static final double PROB_CEILING = 0.97;
  public static final double SCALE_AVG = 10.0;

  // --- Shot base rates (calibrated §3.4 against ~47% FG / ~36% 3P) ---
  private final double baseDrive;
  private final double basePerimeter;
  private final double baseThree;
  private final double basePost;

  // --- Turnover base rate (per possession; calibrated §3.4 toward ~14 TO/team) ---
  private final double baseTurnover;

  // #030 A2/F · ⚠ not a points lever: tune against FGA (engine-traps)
  private final double baseNoBasketFoul;

  // #030 · ⚠ multipliers, not probabilities; DRIVE = 1.0 is the anchor
  private final double foulMultDrive;

  private final double foulMultPost;
  private final double foulMultPerimeter;
  private final double foulMultThree;

  // #030 B: a multiplier relative to DRIVE, read by both foul rolls
  public double foulMultiplier(ShotType shotType) {
    return switch (shotType) {
      case DRIVE -> foulMultDrive;
      case POST -> foulMultPost;
      case PERIMETER -> foulMultPerimeter;
      case THREE -> foulMultThree;
    };
  }

  // --- Free throw ---
  private final double ftBase;
  public static final double FT_SENSITIVITY = 0.20;
  public static final int FREE_THROWS_PER_FOUL = 2;

  // --- Rebounding and loose balls ---
  // Rebounding (§3.3); contests reuse SENSITIVITY
  private final double baseOffensiveRebound;

  // ⚠ Counts every offense retention, not just rebounds (game.md)
  private final int maxOffensiveRetentionsPerPossession;

  // #043 D · a rule, not a tunable · ⚠ do not iterate on it (engine-traps)
  public static final double FREE_THROW_REBOUND_LEAN = 0.68;

  // #044 A/B · ⚠ the multiplier, not the realized share; never back-solve it
  private final double offensiveRebounderShotWeight;

  // #044 E · a rule, not a tunable; keys off shooter == rebounder
  public static final double OFFENSIVE_REBOUNDER_ASSIST_LEAN = 0.5;

  // #026 · raw weights, normalized by MissedShotResolver
  private final double oobTotalWeight;

  private final double oobDefenseWeight;
  private final double oobOffenseWeight;

  // --- Blocks ---
  // #025 · #046
  private final double baseBlockDrive;

  private final double baseBlockPost;
  private final double baseBlockPerimeter;
  private final double baseBlockThree;

  // #025 B2 · #055 A
  public static final double BLOCK_SENSITIVITY = 0.00876;

  // #025 D · raw weights, normalized by BlockResolver
  private final double blockRecoveredDefense;

  private final double blockRecoveredOffense;
  private final double blockOobDefense;
  private final double blockOobOffense;

  // --- Turnover causes ---
  // #027 B · raw weights, normalized per turnover
  private final double toWeightStolen;

  private final double toWeightShotClock;
  private final double toWeightOffensiveFoul;
  private final double toWeightBadPass;
  private final double toWeightTravelling;
  private final double toWeightDoubleDribble;
  private final double toWeightLostBallOob;
  private final double toWeightThreeSeconds;
  private final double toWeightEightSecondsBackcourt;
  private final double toWeightOverAndBack;

  // #027 C
  public static final double TO_CAUSE_SENSITIVITY = 0.20;

  // --- Rebounding fouls and the bonus ---
  // #028 C
  private final double reboundFoulBase;

  // #028 · raw weights; only the ratio matters
  private final double reboundFoulDefenseWeight;

  private final double reboundFoulOffenseWeight;

  // #028 C · #055 A · rare event: its own sensitivity, floor-free
  public static final double REBOUND_FOUL_SENSITIVITY = 0.0073;

  // #028 A1 · the Nth foul awards the bonus itself
  private final int bonusFoulsPerPeriod;

  // --- And-1 ---
  // #029
  private final double andOneBase;

  // #029 C · #055 A · rides rareEventProbability, floor-free (the #028 trap)
  public static final double AND_ONE_SENSITIVITY = 0.0073;

  // #029 B
  public static final int AND_ONE_FREE_THROWS = 1;

  // --- Coach modifiers ---
  // #022 A
  public static final double COACH_SENSITIVITY = 0.20;

  // --- Minutes, fatigue and substitution ---
  // #023 F
  private final int foulOutLimit;

  // #023 A
  public static final int MINUTES_PER_PERIOD = 12;

  public static final int OT_MINUTES = 5;

  // #023 B
  public static final double MAX_ENERGY = 100.0;

  /** At endurance 10 this is the raw drain; higher endurance drains less. */
  private final double energyDrainPerPossession;

  // #023 B
  public static final double ENDURANCE_DRAIN_SENSITIVITY = 0.6;

  private final double minDrainScale;
  private final double energyRecoveryPerPossession;

  // #023 B: ×1.0 at full energy, (1 − fatigueMaxPenalty) at zero
  private final double fatigueMaxPenalty;

  /** Scaled per-coach by {@code substitutionAggressiveness} — higher pulls earlier. */
  private final double baseSubEnergyThreshold;

  // #023 C: starters tolerate more fatigue
  private final double starterSubThresholdBonus;

  /** A benched player may return from fatigue only at or above this energy (#051 B). */
  private final double subReentryEnergyThreshold;

  /** The closing window: the last fraction of regulation, plus all of overtime (#051 F). */
  public static final double CLOSING_WINDOW_FRACTION = 0.10;

  /** A defensive swap is considered only within this many points either way (#054 A). */
  public static final int DEFENSIVE_SWAP_MARGIN = 10;

  // #023 D · forced (foul-out) subs may use the full squad
  private final int baseRotationDepth;

  /** Fatigue subs are checked every this many rotation steps, counted across the game (#053 A). */
  private final int fatigueCheckInterval;

  // #054 B · per closing-window defensive step, × the coach factor
  private final double defensiveSwapProbability;

  // --- Foul trouble ---
  // #031 B, #051 D · PROBABILITIES per new foul, by foul count · ⚠ saturated (engine-traps)
  private final double[] foulTroubleSitProbabilities;

  // #031 B · ⚠ positive on purpose: better players are benched MORE readily
  public static final double FOUL_TROUBLE_VALUE_SENSITIVITY = 0.55;

  // #031 B
  private final double foulTroubleStarterBonus;

  private final double foulTroubleBenchDiscountPerSlot;
  private final double foulTroubleMinRosterFactor;

  // --- Technical fouls ---
  // #032 B2 · ⚠ a per-team-per-game RATE, not a per-check probability
  private final double technicalFoulsPerTeamGame;

  // #032 F · a derived predicate, no stored flag
  public static final int TECHNICAL_EJECTION_LIMIT = 2;

  // #032 · named apart from AND_ONE_FREE_THROWS on purpose (#030 C)
  public static final int TECHNICAL_FREE_THROWS = 1;

  // --- Flagrant fouls ---
  // #034 G · ⚠ a per-team-per-game RATE, not a per-foul probability
  private final double flagrantFoulsPerTeamGame;

  // #034 E · a share of an already-rolled flagrant; no clamp
  private final double flagrantTwoShare;

  // --- Shooting-foul composition ---
  // #039 · ⚠ priced by the penalty rate; tune against measured FTA (engine-traps)
  private final double nonShootingFoulShare;

  // #047 · by foul count, the chance a defender keeps his own foul
  private final double[] foulTroubleKeepProbabilities;

  // --- Shot mix ---
  // #040 C · raw weights · ⚠ shares of DRAWS, not charged attempts (engine-traps)
  private final double shotShareDrive;

  private final double shotSharePerimeter;
  private final double shotSharePost;
  private final double shotShareThree;

  // #040 C/J · ⚠ invisible in the aggregates; check it per player (engine-traps)
  public static final double SHOT_MIX_SENSITIVITY = 0.5;

  // --- Flagrant rules ---
  // #034 F
  public static final int FLAGRANT_EJECTION_LIMIT = 1;

  // #034 C · ⚠ replaces the underlying foul's award, does not add to it
  public static final int FLAGRANT_FREE_THROWS = 2;

  // #034 G · ⚠ measured, not tuned: re-measure after any foul-rate or shot-mix move
  public static final double PERSONAL_FOULS_PER_TEAM_GAME = 19.08;

  // --- Assists ---
  // #022 B: at an average-passing supporting cast (the other four)
  private final double baseAssist;

  public static final double ASSIST_SENSITIVITY = 0.30;

  // --- Coach effects on shot-making and efficiency ---
  // #022 C · #055 A
  public static final double ACUMEN_SENSITIVITY = 0.00365;

  // #022 C · #055 A
  public static final double TEAM_EFFICIENCY_SENSITIVITY = 0.00584;

  // #022 A · a null attribute is league-average
  public double coachModifier(Integer attr) {
    double a = (attr == null) ? SCALE_AVG : attr.doubleValue();
    return 1.0 + COACH_SENSITIVITY * (a - SCALE_AVG) / SCALE_AVG;
  }

  // #022 B
  public double assistProbability(double supportingCastPassing) {
    double p = baseAssist + ASSIST_SENSITIVITY * (supportingCastPassing - SCALE_AVG) / SCALE_AVG;
    return clampProbability(p);
  }

  // #022 C
  public double chemistryMakeMultiplier(double acumen, double teamOffense, double oppTeamDefense) {
    double acumenFactor = 1.0 + ACUMEN_SENSITIVITY * (acumen - SCALE_AVG) / SCALE_AVG;
    double teamFactor =
        1.0 + TEAM_EFFICIENCY_SENSITIVITY * (teamOffense - oppTeamDefense) / SCALE_AVG;
    return acumenFactor * teamFactor;
  }

  // #023 B
  public double energyDrain(double endurance) {
    double scale = 1.0 - ENDURANCE_DRAIN_SENSITIVITY * (endurance - SCALE_AVG) / SCALE_AVG;
    scale = Math.max(minDrainScale, scale);
    return energyDrainPerPossession * scale;
  }

  // #023 B
  public double fatigueFactor(double energy) {
    double frac = Math.max(0.0, Math.min(1.0, energy / MAX_ENERGY));
    return 1.0 - fatigueMaxPenalty * (1.0 - frac);
  }

  // #023 D
  public double rotationModifier(Integer attr) {
    return coachModifier(attr);
  }

  // #023 D
  public int rotationDepth(double rotationDepthFactor) {
    int depth = (int) Math.round(baseRotationDepth * rotationDepthFactor);
    return Math.max(1, depth);
  }

  // #023 C/D
  public double subEnergyThreshold(double subAggressivenessFactor, boolean starter) {
    double threshold = baseSubEnergyThreshold * subAggressivenessFactor;
    if (starter) {
      threshold -= starterSubThresholdBonus;
    }
    return threshold;
  }

  // #031 B, #051 D · per new foul · ⚠ floor-free: PROB_FLOOR would bench a 0-foul player
  public double foulTroubleSitProbability(
      int foulCount,
      double subAggressivenessFactor,
      double valueComposite,
      boolean starter,
      Integer rotationOrder) {
    if (foulCount < 0 || foulCount >= foulTroubleSitProbabilities.length) {
      return 0.0;
    }
    double base = foulTroubleSitProbabilities[foulCount];
    if (base <= 0.0) {
      return 0.0;
    }
    double valueFactor =
        1.0 + FOUL_TROUBLE_VALUE_SENSITIVITY * (valueComposite - SCALE_AVG) / SCALE_AVG;
    double p =
        base
            * subAggressivenessFactor
            * Math.max(0.0, valueFactor)
            * rosterProtectionFactor(starter, rotationOrder);
    return clampRareProbability(p);
  }

  // #031 B
  public double rosterProtectionFactor(boolean starter, Integer rotationOrder) {
    if (starter) {
      return 1.0 + foulTroubleStarterBonus;
    }
    int slot = (rotationOrder == null) ? 1 : Math.max(1, rotationOrder);
    double factor = 1.0 - foulTroubleBenchDiscountPerSlot * slot;
    return Math.max(foulTroubleMinRosterFactor, factor);
  }

  // #027 C · floored so a lean never zeroes a cause
  public double turnoverCauseLean(double deviation) {
    double factor = 1.0 + TO_CAUSE_SENSITIVITY * deviation / SCALE_AVG;
    return Math.max(0.05, factor);
  }

  public double clampProbability(double p) {
    return Math.max(PROB_FLOOR, Math.min(PROB_CEILING, p));
  }

  // #032 H · ⚠ PROB_FLOOR makes a rare event's knob tunable only upward (engine-traps)
  public double clampRareProbability(double p) {
    return Math.max(0.0, Math.min(PROB_CEILING, p));
  }

  // #032 B · ⚠ the ×2 is load-bearing: both rotations advance every possession
  public double technicalFoulProbability() {
    int nominalChecks = defaultPossessionsPerPeriod * PERIODS * 2;
    return clampRareProbability(technicalFoulsPerTeamGame / nominalChecks);
  }

  // #034 A/G · ⚠ the divisor is measured, so a foul-rate move moves this too
  public double flagrantFoulProbability() {
    return clampRareProbability(flagrantFoulsPerTeamGame / PERSONAL_FOULS_PER_TEAM_GAME);
  }

  // #028 C
  public double rareEventProbability(
      double base, double drivingSkill, double opposingSkill, double sensitivity) {
    double p = base + sensitivity * (drivingSkill - opposingSkill) / SCALE_AVG;
    return clampRareProbability(p);
  }

  /** The off-rebound and no-basket-foul contests, at {@link #SENSITIVITY}. */
  public double contestProbability(double base, double offenseSkill, double defenseSkill) {
    return contestProbability(base, offenseSkill, defenseSkill, SENSITIVITY);
  }

  private double contestProbability(
      double base, double offenseSkill, double defenseSkill, double sensitivity) {
    double p = base + sensitivity * (offenseSkill - defenseSkill) / SCALE_AVG;
    return clampProbability(p);
  }

  /** The make contest, at {@link #SHOT_SENSITIVITY} (#055 A). */
  public double shotContestProbability(double base, double offenseSkill, double defenseSkill) {
    return contestProbability(base, offenseSkill, defenseSkill, SHOT_SENSITIVITY);
  }

  // #025 B2 · #046
  public double blockProbability(double base, double defenderBlockSkill, double shooterFinishing) {
    double p = base + BLOCK_SENSITIVITY * (defenderBlockSkill - shooterFinishing) / SCALE_AVG;
    return clampRareProbability(p);
  }

  // #048 · floor-free; scaled by the defending coach's defensivePressure
  public double turnoverProbability(
      double avgDefense, double ballSecurity, double defensivePressure) {
    return clampRareProbability(
        defensivePressure
            * rareEventProbability(baseTurnover, avgDefense, ballSecurity, SENSITIVITY));
  }

  public double freeThrowProbability(double freeThrowSkill) {
    double p = ftBase + (freeThrowSkill - SCALE_AVG) / SCALE_AVG * FT_SENSITIVITY;
    return clampProbability(p);
  }

  // Constructor binding: accessor names map to keys (baseThree() -> sim.base-three)
  public SimConfig(
      @Positive int defaultPossessionsPerPeriod,
      @Positive int otPossessionsPerPeriod,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseDrive,
      @DecimalMin("0.0") @DecimalMax("1.0") double basePerimeter,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseThree,
      @DecimalMin("0.0") @DecimalMax("1.0") double basePost,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseTurnover,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseNoBasketFoul,
      @DecimalMin("0.0") double foulMultDrive,
      @DecimalMin("0.0") double foulMultPost,
      @DecimalMin("0.0") double foulMultPerimeter,
      @DecimalMin("0.0") double foulMultThree,
      @DecimalMin("0.0") @DecimalMax("1.0") double ftBase,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseOffensiveRebound,
      @DecimalMin("0.0") double offensiveRebounderShotWeight,
      @Positive int maxOffensiveRetentionsPerPossession,
      @DecimalMin("0.0") @DecimalMax("1.0") double oobTotalWeight,
      @DecimalMin("0.0") double oobDefenseWeight,
      @DecimalMin("0.0") double oobOffenseWeight,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseBlockDrive,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseBlockPost,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseBlockPerimeter,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseBlockThree,
      @DecimalMin("0.0") double blockRecoveredDefense,
      @DecimalMin("0.0") double blockRecoveredOffense,
      @DecimalMin("0.0") double blockOobDefense,
      @DecimalMin("0.0") double blockOobOffense,
      @DecimalMin("0.0") double toWeightStolen,
      @DecimalMin("0.0") double toWeightShotClock,
      @DecimalMin("0.0") double toWeightOffensiveFoul,
      @DecimalMin("0.0") double toWeightBadPass,
      @DecimalMin("0.0") double toWeightTravelling,
      @DecimalMin("0.0") double toWeightDoubleDribble,
      @DecimalMin("0.0") double toWeightLostBallOob,
      @DecimalMin("0.0") double toWeightThreeSeconds,
      @DecimalMin("0.0") double toWeightEightSecondsBackcourt,
      @DecimalMin("0.0") double toWeightOverAndBack,
      @DecimalMin("0.0") @DecimalMax("1.0") double reboundFoulBase,
      @DecimalMin("0.0") double reboundFoulDefenseWeight,
      @DecimalMin("0.0") double reboundFoulOffenseWeight,
      @Positive int bonusFoulsPerPeriod,
      @DecimalMin("0.0") @DecimalMax("1.0") double andOneBase,
      @Positive int foulOutLimit,
      @DecimalMin("0.0") double energyDrainPerPossession,
      @DecimalMin("0.0") @DecimalMax("1.0") double minDrainScale,
      @DecimalMin("0.0") double energyRecoveryPerPossession,
      @DecimalMin("0.0") @DecimalMax("1.0") double fatigueMaxPenalty,
      @DecimalMin("0.0") double baseSubEnergyThreshold,
      @DecimalMin("0.0") double starterSubThresholdBonus,
      @DecimalMin("0.0") @DecimalMax("100.0") double subReentryEnergyThreshold,
      @Positive int baseRotationDepth,
      @Positive int fatigueCheckInterval,
      @DecimalMin("0.0") @DecimalMax("1.0") double defensiveSwapProbability,
      @NotNull
          @Size(
              min = 7,
              max = 7,
              message =
                  "sim.foul-trouble-sit-probabilities must have exactly 7 entries (foul counts"
                      + " 0-6)")
          double[] foulTroubleSitProbabilities,
      @DecimalMin("0.0") double foulTroubleStarterBonus,
      @DecimalMin("0.0") double foulTroubleBenchDiscountPerSlot,
      @DecimalMin("0.0") double foulTroubleMinRosterFactor,
      @DecimalMin("0.0") double technicalFoulsPerTeamGame,
      @DecimalMin("0.0") double flagrantFoulsPerTeamGame,
      @DecimalMin("0.0") @DecimalMax("1.0") double flagrantTwoShare,
      @DecimalMin("0.0") @DecimalMax("1.0") double nonShootingFoulShare,
      @NotNull
          @Size(
              min = 7,
              max = 7,
              message =
                  "sim.foul-trouble-keep-probabilities must have exactly 7 entries (foul counts"
                      + " 0-6)")
          double[] foulTroubleKeepProbabilities,
      @DecimalMin("0.0") double shotShareDrive,
      @DecimalMin("0.0") double shotSharePerimeter,
      @DecimalMin("0.0") double shotSharePost,
      @DecimalMin("0.0") double shotShareThree,
      @DecimalMin("0.0") @DecimalMax("1.0") double baseAssist) {
    this.defaultPossessionsPerPeriod = defaultPossessionsPerPeriod;
    this.otPossessionsPerPeriod = otPossessionsPerPeriod;
    this.baseDrive = baseDrive;
    this.basePerimeter = basePerimeter;
    this.baseThree = baseThree;
    this.basePost = basePost;
    this.baseTurnover = baseTurnover;
    this.baseNoBasketFoul = baseNoBasketFoul;
    this.foulMultDrive = foulMultDrive;
    this.foulMultPost = foulMultPost;
    this.foulMultPerimeter = foulMultPerimeter;
    this.foulMultThree = foulMultThree;
    this.ftBase = ftBase;
    this.baseOffensiveRebound = baseOffensiveRebound;
    this.offensiveRebounderShotWeight = offensiveRebounderShotWeight;
    this.maxOffensiveRetentionsPerPossession = maxOffensiveRetentionsPerPossession;
    this.oobTotalWeight = oobTotalWeight;
    this.oobDefenseWeight = oobDefenseWeight;
    this.oobOffenseWeight = oobOffenseWeight;
    this.baseBlockDrive = baseBlockDrive;
    this.baseBlockPost = baseBlockPost;
    this.baseBlockPerimeter = baseBlockPerimeter;
    this.baseBlockThree = baseBlockThree;
    this.blockRecoveredDefense = blockRecoveredDefense;
    this.blockRecoveredOffense = blockRecoveredOffense;
    this.blockOobDefense = blockOobDefense;
    this.blockOobOffense = blockOobOffense;
    this.toWeightStolen = toWeightStolen;
    this.toWeightShotClock = toWeightShotClock;
    this.toWeightOffensiveFoul = toWeightOffensiveFoul;
    this.toWeightBadPass = toWeightBadPass;
    this.toWeightTravelling = toWeightTravelling;
    this.toWeightDoubleDribble = toWeightDoubleDribble;
    this.toWeightLostBallOob = toWeightLostBallOob;
    this.toWeightThreeSeconds = toWeightThreeSeconds;
    this.toWeightEightSecondsBackcourt = toWeightEightSecondsBackcourt;
    this.toWeightOverAndBack = toWeightOverAndBack;
    this.reboundFoulBase = reboundFoulBase;
    this.reboundFoulDefenseWeight = reboundFoulDefenseWeight;
    this.reboundFoulOffenseWeight = reboundFoulOffenseWeight;
    this.bonusFoulsPerPeriod = bonusFoulsPerPeriod;
    this.andOneBase = andOneBase;
    this.foulOutLimit = foulOutLimit;
    this.energyDrainPerPossession = energyDrainPerPossession;
    this.minDrainScale = minDrainScale;
    this.energyRecoveryPerPossession = energyRecoveryPerPossession;
    this.fatigueMaxPenalty = fatigueMaxPenalty;
    this.baseSubEnergyThreshold = baseSubEnergyThreshold;
    this.starterSubThresholdBonus = starterSubThresholdBonus;
    this.subReentryEnergyThreshold = subReentryEnergyThreshold;
    this.baseRotationDepth = baseRotationDepth;
    this.fatigueCheckInterval = fatigueCheckInterval;
    this.defensiveSwapProbability = defensiveSwapProbability;
    this.foulTroubleSitProbabilities = foulTroubleSitProbabilities;
    this.foulTroubleStarterBonus = foulTroubleStarterBonus;
    this.foulTroubleBenchDiscountPerSlot = foulTroubleBenchDiscountPerSlot;
    this.foulTroubleMinRosterFactor = foulTroubleMinRosterFactor;
    this.technicalFoulsPerTeamGame = technicalFoulsPerTeamGame;
    this.flagrantFoulsPerTeamGame = flagrantFoulsPerTeamGame;
    this.flagrantTwoShare = flagrantTwoShare;
    this.nonShootingFoulShare = nonShootingFoulShare;
    this.foulTroubleKeepProbabilities = foulTroubleKeepProbabilities;
    this.shotShareDrive = shotShareDrive;
    this.shotSharePerimeter = shotSharePerimeter;
    this.shotSharePost = shotSharePost;
    this.shotShareThree = shotShareThree;
    this.baseAssist = baseAssist;
  }

  /** Property {@code sim.default-possessions-per-period}. */
  public int defaultPossessionsPerPeriod() {
    return defaultPossessionsPerPeriod;
  }

  /** Property {@code sim.ot-possessions-per-period}. */
  public int otPossessionsPerPeriod() {
    return otPossessionsPerPeriod;
  }

  /** Property {@code sim.base-drive}. */
  public double baseDrive() {
    return baseDrive;
  }

  /** Property {@code sim.base-perimeter}. */
  public double basePerimeter() {
    return basePerimeter;
  }

  /** Property {@code sim.base-three}. */
  public double baseThree() {
    return baseThree;
  }

  /** Property {@code sim.base-post}. */
  public double basePost() {
    return basePost;
  }

  /** Property {@code sim.base-turnover}. */
  public double baseTurnover() {
    return baseTurnover;
  }

  /** Property {@code sim.base-no-basket-foul}. */
  public double baseNoBasketFoul() {
    return baseNoBasketFoul;
  }

  /** Property {@code sim.foul-mult-drive}. */
  public double foulMultDrive() {
    return foulMultDrive;
  }

  /** Property {@code sim.foul-mult-post}. */
  public double foulMultPost() {
    return foulMultPost;
  }

  /** Property {@code sim.foul-mult-perimeter}. */
  public double foulMultPerimeter() {
    return foulMultPerimeter;
  }

  /** Property {@code sim.foul-mult-three}. */
  public double foulMultThree() {
    return foulMultThree;
  }

  /** Property {@code sim.ft-base}. */
  public double ftBase() {
    return ftBase;
  }

  /** Property {@code sim.base-offensive-rebound}. */
  public double baseOffensiveRebound() {
    return baseOffensiveRebound;
  }

  /** Property {@code sim.offensive-rebounder-shot-weight} (#044 A/B). */
  public double offensiveRebounderShotWeight() {
    return offensiveRebounderShotWeight;
  }

  /** Property {@code sim.max-offensive-retentions-per-possession}. */
  public int maxOffensiveRetentionsPerPossession() {
    return maxOffensiveRetentionsPerPossession;
  }

  /** Property {@code sim.oob-total-weight}. */
  public double oobTotalWeight() {
    return oobTotalWeight;
  }

  /** Property {@code sim.oob-defense-weight}. */
  public double oobDefenseWeight() {
    return oobDefenseWeight;
  }

  /** Property {@code sim.oob-offense-weight}. */
  public double oobOffenseWeight() {
    return oobOffenseWeight;
  }

  /** Property {@code sim.base-block-drive}. */
  public double baseBlockDrive() {
    return baseBlockDrive;
  }

  /** Property {@code sim.base-block-post}. */
  public double baseBlockPost() {
    return baseBlockPost;
  }

  /** Property {@code sim.base-block-perimeter}. */
  public double baseBlockPerimeter() {
    return baseBlockPerimeter;
  }

  /** Property {@code sim.base-block-three}. */
  public double baseBlockThree() {
    return baseBlockThree;
  }

  /** Property {@code sim.block-recovered-defense}. */
  public double blockRecoveredDefense() {
    return blockRecoveredDefense;
  }

  /** Property {@code sim.block-recovered-offense}. */
  public double blockRecoveredOffense() {
    return blockRecoveredOffense;
  }

  /** Property {@code sim.block-oob-defense}. */
  public double blockOobDefense() {
    return blockOobDefense;
  }

  /** Property {@code sim.block-oob-offense}. */
  public double blockOobOffense() {
    return blockOobOffense;
  }

  /** Property {@code sim.to-weight-stolen}. */
  public double toWeightStolen() {
    return toWeightStolen;
  }

  /** Property {@code sim.to-weight-shot-clock}. */
  public double toWeightShotClock() {
    return toWeightShotClock;
  }

  /** Property {@code sim.to-weight-offensive-foul}. */
  public double toWeightOffensiveFoul() {
    return toWeightOffensiveFoul;
  }

  /** Property {@code sim.to-weight-bad-pass}. */
  public double toWeightBadPass() {
    return toWeightBadPass;
  }

  /** Property {@code sim.to-weight-travelling}. */
  public double toWeightTravelling() {
    return toWeightTravelling;
  }

  /** Property {@code sim.to-weight-double-dribble}. */
  public double toWeightDoubleDribble() {
    return toWeightDoubleDribble;
  }

  /** Property {@code sim.to-weight-lost-ball-oob}. */
  public double toWeightLostBallOob() {
    return toWeightLostBallOob;
  }

  /** Property {@code sim.to-weight-three-seconds}. */
  public double toWeightThreeSeconds() {
    return toWeightThreeSeconds;
  }

  /** Property {@code sim.to-weight-eight-seconds-backcourt}. */
  public double toWeightEightSecondsBackcourt() {
    return toWeightEightSecondsBackcourt;
  }

  /** Property {@code sim.to-weight-over-and-back}. */
  public double toWeightOverAndBack() {
    return toWeightOverAndBack;
  }

  /** Property {@code sim.rebound-foul-base}. */
  public double reboundFoulBase() {
    return reboundFoulBase;
  }

  /** Property {@code sim.rebound-foul-defense-weight}. */
  public double reboundFoulDefenseWeight() {
    return reboundFoulDefenseWeight;
  }

  /** Property {@code sim.rebound-foul-offense-weight}. */
  public double reboundFoulOffenseWeight() {
    return reboundFoulOffenseWeight;
  }

  /** Property {@code sim.bonus-fouls-per-period}. */
  public int bonusFoulsPerPeriod() {
    return bonusFoulsPerPeriod;
  }

  /** Property {@code sim.and-one-base}. */
  public double andOneBase() {
    return andOneBase;
  }

  /** Property {@code sim.foul-out-limit}. */
  public int foulOutLimit() {
    return foulOutLimit;
  }

  /** Property {@code sim.energy-drain-per-possession}. */
  public double energyDrainPerPossession() {
    return energyDrainPerPossession;
  }

  /** Property {@code sim.min-drain-scale}. */
  public double minDrainScale() {
    return minDrainScale;
  }

  /** Property {@code sim.energy-recovery-per-possession}. */
  public double energyRecoveryPerPossession() {
    return energyRecoveryPerPossession;
  }

  /** Property {@code sim.fatigue-max-penalty}. */
  public double fatigueMaxPenalty() {
    return fatigueMaxPenalty;
  }

  /** Property {@code sim.base-sub-energy-threshold}. */
  public double baseSubEnergyThreshold() {
    return baseSubEnergyThreshold;
  }

  /** Property {@code sim.starter-sub-threshold-bonus}. */
  public double starterSubThresholdBonus() {
    return starterSubThresholdBonus;
  }

  /** Property {@code sim.sub-reentry-energy-threshold}. */
  public double subReentryEnergyThreshold() {
    return subReentryEnergyThreshold;
  }

  /** Property {@code sim.base-rotation-depth}. */
  public int baseRotationDepth() {
    return baseRotationDepth;
  }

  /** Property {@code sim.fatigue-check-interval}. */
  public int fatigueCheckInterval() {
    return fatigueCheckInterval;
  }

  /** Property {@code sim.defensive-swap-probability}. */
  public double defensiveSwapProbability() {
    return defensiveSwapProbability;
  }

  /** Property {@code sim.foul-trouble-sit-probabilities}. */
  public double[] foulTroubleSitProbabilities() {
    return foulTroubleSitProbabilities;
  }

  /** Property {@code sim.foul-trouble-starter-bonus}. */
  public double foulTroubleStarterBonus() {
    return foulTroubleStarterBonus;
  }

  /** Property {@code sim.foul-trouble-bench-discount-per-slot}. */
  public double foulTroubleBenchDiscountPerSlot() {
    return foulTroubleBenchDiscountPerSlot;
  }

  /** Property {@code sim.foul-trouble-min-roster-factor}. */
  public double foulTroubleMinRosterFactor() {
    return foulTroubleMinRosterFactor;
  }

  /** Property {@code sim.technical-fouls-per-team-game}. */
  public double technicalFoulsPerTeamGame() {
    return technicalFoulsPerTeamGame;
  }

  /** Property {@code sim.flagrant-fouls-per-team-game}. */
  public double flagrantFoulsPerTeamGame() {
    return flagrantFoulsPerTeamGame;
  }

  /** Property {@code sim.flagrant-two-share}. */
  public double flagrantTwoShare() {
    return flagrantTwoShare;
  }

  /** Property {@code sim.non-shooting-foul-share}. */
  public double nonShootingFoulShare() {
    return nonShootingFoulShare;
  }

  /** Property {@code sim.foul-trouble-keep-probabilities}. */
  public double[] foulTroubleKeepProbabilities() {
    return foulTroubleKeepProbabilities;
  }

  // #047 · counts past the table use its last entry
  public double foulTroubleKeepProbability(int foulCount) {
    int i = Math.max(0, Math.min(foulCount, foulTroubleKeepProbabilities.length - 1));
    return foulTroubleKeepProbabilities[i];
  }

  /** Property {@code sim.shot-share-drive} (#040 C); a raw weight. */
  public double shotShareDrive() {
    return shotShareDrive;
  }

  /** Property {@code sim.shot-share-perimeter} (#040 C); a raw weight. */
  public double shotSharePerimeter() {
    return shotSharePerimeter;
  }

  /** Property {@code sim.shot-share-post} (#040 C); a raw weight. */
  public double shotSharePost() {
    return shotSharePost;
  }

  /** Property {@code sim.shot-share-three} (#040 C); a raw weight. */
  public double shotShareThree() {
    return shotShareThree;
  }

  // #040 C · raw; the caller normalizes
  public double shotShare(ShotType type) {
    return switch (type) {
      case DRIVE -> shotShareDrive;
      case PERIMETER -> shotSharePerimeter;
      case POST -> shotSharePost;
      case THREE -> shotShareThree;
    };
  }

  /** Property {@code sim.base-assist}. */
  public double baseAssist() {
    return baseAssist;
  }

  /** #035 E: the baseline profile, bound from the 67 tunables' only copy. */
  public static SimConfig baseline() {
    Properties props = new Properties();
    try (InputStream in = new ClassPathResource(BASELINE_PROFILE_RESOURCE).getInputStream()) {
      props.load(in);
    } catch (IOException e) {
      throw new IllegalStateException(
          "Could not read "
              + BASELINE_PROFILE_RESOURCE
              + " — it is the only copy of the 67 profilable constants",
          e);
    }
    StandardEnvironment env = new StandardEnvironment();
    env.getPropertySources().addFirst(new PropertiesPropertySource("baseline", props));
    return new Binder(ConfigurationPropertySources.get(env))
        .bind("sim", SimConfig.class)
        .orElseThrow(() ->
            new IllegalStateException("Could not bind sim.* from " + BASELINE_PROFILE_RESOURCE));
  }

  /** The baseline profile file — the single copy of the 67 profilable values. */
  public static final String BASELINE_PROFILE_RESOURCE = "application-baseline.properties";
}
