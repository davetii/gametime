package software.daveturner.gametime.sim;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import software.daveturner.gametime.model.LineupRole;
import software.daveturner.gametime.model.Player;
import software.daveturner.gametime.model.PlayerSkills;
import software.daveturner.gametime.model.RosterEntry;

public class PlayerGameState {

  private final String playerId;
  private final String teamId;

  // §3.5 rotation identity; a STARTER has a null rotationOrder (#014)
  private final boolean starter;
  private final Integer rotationOrder;

  // #023 B: endurance slows drain, energy speeds recovery; neither seeds the start
  private final double endurance;
  private final double energy;

  // Jump-ball inputs, read straight from the attributes (#049 C, D).
  private final boolean center;
  private final double size;
  private final double jumpWeight;
  // The position groups a substitute must share with him (#052 A).
  private final Set<PositionGroup> groups;

  // Offensive skills (converted to double at engine boundary)
  private final double drive;
  private final double finishing;
  private final double perimeter;
  private final double post;
  private final double longRange;
  private final double ballSecurity;
  private final double freeThrows;
  private final double foulDrawing;

  // Defensive skills
  private final double individualDefense;
  private final double rimProtection;
  private final double shotContest;
  private final double stealing;
  private final double foulProne;

  // Rebounding skills (§3.3)
  private final double offenseRebound;
  private final double defenseRebound;

  // Team chemistry skills (§3.4)
  private final double teamOffense;
  private final double teamDefense;
  private final double passing;
  private final double acumen;

  // Box score accumulators
  private int points;
  private int fieldGoalsAttempted;
  private int fieldGoalsMade;
  private int threePointersAttempted;
  private int threePointersMade;
  private int freeThrowsAttempted;
  private int freeThrowsMade;
  private int turnovers;
  private int steals;
  private int blocks;
  private int fouls;
  // #032 E · ⚠ kept apart from fouls: a technical never feeds the six
  private int technicalFouls;
  // #034 F/I · ⚠ ejection causes, not fouls: the flagrant is already in fouls
  private int flagrantTwos;
  private int offensiveRebounds;
  private int defensiveRebounds;
  private int assists;

  // #023 A: within-game only
  private double currentEnergy;
  private int onFloorPossessions;

  // ⚠ Not onFloorPossessions: a sub can score before his first drain (game.md BoxScore)
  private boolean tookFloor;

  // In the opening five (#045 E) — not the same as `starter` (lineupRole).
  private boolean startedGame;

  // #051 D/E: fouls at the last bench decision, and the period he sits through
  private int foulsAtLastBenchDecision;
  private int heldThroughPeriod;

  private final SimConfig config;

  public PlayerGameState(String playerId, String teamId, RosterEntry entry, SimConfig config) {
    this.playerId = playerId;
    this.teamId = teamId;
    this.config = config;
    Player player = Objects.requireNonNull(entry.getPlayer());
    // A null lineupRole ⇒ not a starter
    this.starter = entry.getLineupRole() == LineupRole.STARTER;
    this.rotationOrder = entry.getRotationOrder();
    this.endurance = attrToDouble(player.getEndurance());
    this.energy = attrToDouble(player.getEnergy());
    // A full tank for everyone (#023 B, engine-traps)
    this.currentEnergy = SimConfig.MAX_ENERGY;
    this.center = player.getPosition() == Player.PositionEnum.C;
    this.groups = Collections.unmodifiableSet(PositionGroup.of(player.getPosition()));
    this.size = attrToDouble(player.getSize());
    this.jumpWeight =
        size
            + attrToDouble(player.getAgility())
            + attrToDouble(player.getVerticality())
            + attrToDouble(player.getWingspan())
            + attrToDouble(player.getStrength());
    PlayerSkills skills = Objects.requireNonNull(player.getSkills());
    this.drive = toDouble(skills.getDrive());
    this.finishing = toDouble(skills.getFinishing());
    this.perimeter = toDouble(skills.getPerimeter());
    this.post = toDouble(skills.getPost());
    this.longRange = toDouble(skills.getLongRange());
    this.ballSecurity = toDouble(skills.getBallSecurity());
    this.freeThrows = toDouble(skills.getFreeThrows());
    this.foulDrawing = toDouble(skills.getFoulDrawing());
    this.individualDefense = toDouble(skills.getIndividualDefense());
    this.rimProtection = toDouble(skills.getRimProtection());
    this.shotContest = toDouble(skills.getShotContest());
    this.stealing = toDouble(skills.getStealing());
    this.foulProne = toDouble(skills.getFoulProne());
    this.offenseRebound = toDouble(skills.getOffenseRebound());
    this.defenseRebound = toDouble(skills.getDefenseRebound());
    this.teamOffense = toDouble(skills.getTeamOffense());
    this.teamDefense = toDouble(skills.getTeamDefense());
    this.passing = toDouble(skills.getPassing());
    this.acumen = toDouble(skills.getAcumen());
  }

  private static double toDouble(BigDecimal bd) {
    return bd == null ? SimConfig.SCALE_AVG : bd.doubleValue();
  }

  // Attributes, not skills; null ⇒ league average
  private static double attrToDouble(Integer attr) {
    return attr == null ? SimConfig.SCALE_AVG : attr.doubleValue();
  }

  // --- Fatigue / rotation state (§3.5) ---

  public boolean isStarter() {
    return starter;
  }

  public Integer getRotationOrder() {
    return rotationOrder;
  }

  public boolean isCenter() {
    return center;
  }

  public boolean isIn(PositionGroup group) {
    return groups.contains(group);
  }

  public boolean sharesGroupWith(PlayerGameState other) {
    return !Collections.disjoint(groups, other.groups);
  }

  public double getSize() {
    return size;
  }

  public double getJumpWeight() {
    return jumpWeight;
  }

  public double getEndurance() {
    return endurance;
  }

  public double getEnergy() {
    return energy;
  }

  public double getCurrentEnergy() {
    return currentEnergy;
  }

  public int getOnFloorPossessions() {
    return onFloorPossessions;
  }

  /** The box-score predicate (game.md BoxScore). */
  public boolean tookFloor() {
    return tookFloor;
  }

  /** Mark this player as having taken the floor (starter, or substituted in). */
  public void markTookFloor() {
    this.tookFloor = true;
  }

  public boolean startedGame() {
    return startedGame;
  }

  public void markStartedGame() {
    this.startedGame = true;
  }

  /** He has a foul the foul-trouble bench decision has not yet seen (#051 D). */
  public boolean hasUndecidedFoul() {
    return fouls > foulsAtLastBenchDecision;
  }

  /** Uses up the bench decision for his current fouls (#051 D). */
  public void recordBenchDecision() {
    this.foulsAtLastBenchDecision = fouls;
  }

  /** Benched for fouls: he sits through this period (#051 E). */
  public void holdThroughPeriod(int period) {
    this.heldThroughPeriod = period;
  }

  /** Still sitting out a foul-trouble benching in this period (#051 E). */
  public boolean isHeldIn(int period) {
    return period <= heldThroughPeriod;
  }

  // #023 F: a derived predicate, no stored flag
  public boolean isFouledOut() {
    return fouls >= config.foulOutLimit();
  }

  // #032 F: derived over a monotonic counter; ~0 ejections in the harness is correct
  public boolean isEjected() {
    return technicalFouls >= SimConfig.TECHNICAL_EJECTION_LIMIT;
  }

  // #034 F: derived over a monotonic counter (engine-traps, Refusals)
  public boolean isEjectedForFlagrant() {
    return flagrantTwos >= SimConfig.FLAGRANT_EJECTION_LIMIT;
  }

  // #031 E: derived from fouls, never stored; RotationState decides once per new foul (#051 D)
  public int foulTroubleLevel() {
    return Math.min(fouls, config.foulOutLimit());
  }

  /** Chance he wears his own foul given his foul count: 1.0 = always (#047). */
  public double foulKeepProbability() {
    return config.foulTroubleKeepProbability(foulTroubleLevel());
  }

  // #031 B · player.md, "the value composite"
  public double valueComposite() {
    double offense = (drive + finishing + perimeter + post + longRange) / 5.0;
    return (individualDefense + rimProtection + defenseRebound + offense + offense) / 5.0;
  }

  /** The mean of the five defensive skills, for the late defensive swap (#054 D). */
  public double defenseComposite() {
    return (individualDefense + rimProtection + shotContest + stealing + defenseRebound) / 5.0;
  }

  // #023 B
  public double fatigueFactor() {
    double frac = Math.max(0.0, Math.min(1.0, currentEnergy / SimConfig.MAX_ENERGY));
    return 1.0 - config.fatigueMaxPenalty() * (1.0 - frac);
  }

  // #023 A/B: once per on-floor player per possession
  public void drainForPossession() {
    double scale =
        1.0
            - SimConfig.ENDURANCE_DRAIN_SENSITIVITY
                * (endurance - SimConfig.SCALE_AVG)
                / SimConfig.SCALE_AVG;
    scale = Math.max(config.minDrainScale(), scale);
    currentEnergy = Math.max(0.0, currentEnergy - config.energyDrainPerPossession() * scale);
    onFloorPossessions++;
    tookFloor = true;
  }

  /** Recover energy for one possession spent benched (energy attribute speeds it). */
  public void recoverForPossession() {
    double scale = energy / SimConfig.SCALE_AVG;
    currentEnergy =
        Math.min(
            SimConfig.MAX_ENERGY, currentEnergy + config.energyRecoveryPerPossession() * scale);
  }

  public double offensiveWeight() {
    return drive + finishing + perimeter + post + longRange;
  }

  // #040 A-C · ⚠ selection (how often), not accuracy; see offenseSkillForShot
  public double shotTypeWeight(ShotType type) {
    double modifier =
        1.0
            + SimConfig.SHOT_MIX_SENSITIVITY
                * (shotSelectionSkill(type) - SimConfig.SCALE_AVG)
                / SimConfig.SCALE_AVG;
    return config.shotShare(type) * Math.max(0.0, modifier);
  }

  // #040 B: the same expression as offenseSkillForShot, kept separate on purpose
  private double shotSelectionSkill(ShotType type) {
    return switch (type) {
      case DRIVE -> (drive + finishing) / 2.0;
      case PERIMETER -> perimeter;
      case POST -> post;
      case THREE -> longRange;
    };
  }

  public double offenseSkillForShot(ShotType type) {
    return switch (type) {
      case DRIVE -> (drive + finishing) / 2.0;
      case PERIMETER -> perimeter;
      case POST -> post;
      case THREE -> longRange;
    };
  }

  // Getters
  public String getPlayerId() {
    return playerId;
  }

  public String getTeamId() {
    return teamId;
  }

  public double getDrive() {
    return drive;
  }

  public double getFinishing() {
    return finishing;
  }

  public double getPerimeter() {
    return perimeter;
  }

  public double getPost() {
    return post;
  }

  public double getLongRange() {
    return longRange;
  }

  public double getBallSecurity() {
    return ballSecurity;
  }

  public double getFreeThrows() {
    return freeThrows;
  }

  public double getFoulDrawing() {
    return foulDrawing;
  }

  public double getIndividualDefense() {
    return individualDefense;
  }

  public double getRimProtection() {
    return rimProtection;
  }

  public double getShotContest() {
    return shotContest;
  }

  public double getStealing() {
    return stealing;
  }

  public double getFoulProne() {
    return foulProne;
  }

  public double getOffenseRebound() {
    return offenseRebound;
  }

  public double getDefenseRebound() {
    return defenseRebound;
  }

  public double getTeamOffense() {
    return teamOffense;
  }

  public double getTeamDefense() {
    return teamDefense;
  }

  public double getPassing() {
    return passing;
  }

  public double getAcumen() {
    return acumen;
  }

  // Box score
  public int getPoints() {
    return points;
  }

  public int getFieldGoalsAttempted() {
    return fieldGoalsAttempted;
  }

  public int getFieldGoalsMade() {
    return fieldGoalsMade;
  }

  public int getThreePointersAttempted() {
    return threePointersAttempted;
  }

  public int getThreePointersMade() {
    return threePointersMade;
  }

  public int getFreeThrowsAttempted() {
    return freeThrowsAttempted;
  }

  public int getFreeThrowsMade() {
    return freeThrowsMade;
  }

  public int getTurnovers() {
    return turnovers;
  }

  public int getSteals() {
    return steals;
  }

  public int getBlocks() {
    return blocks;
  }

  /** Personal fouls ONLY — technicals are counted by {@link #getTechnicalFouls()}. */
  public int getFouls() {
    return fouls;
  }

  /** #032 E · #033. */
  public int getTechnicalFouls() {
    return technicalFouls;
  }

  /** #034 F/I · ⚠ ejection causes, not fouls; never add to getFouls(). */
  public int getFlagrantTwos() {
    return flagrantTwos;
  }

  public int getOffensiveRebounds() {
    return offensiveRebounds;
  }

  public int getDefensiveRebounds() {
    return defensiveRebounds;
  }

  public int getAssists() {
    return assists;
  }

  public void recordFieldGoalAttempt() {
    fieldGoalsAttempted++;
  }

  public void recordFieldGoalMade(int pts) {
    fieldGoalsMade++;
    points += pts;
  }

  public void recordThreePointAttempt() {
    threePointersAttempted++;
  }

  public void recordThreePointMade() {
    threePointersMade++;
  }

  public void recordFreeThrowAttempt() {
    freeThrowsAttempted++;
  }

  public void recordFreeThrowMade() {
    freeThrowsMade++;
    points += 1;
  }

  public void recordTurnover() {
    turnovers++;
  }

  public void recordSteal() {
    steals++;
  }

  // #025 F2
  public void recordBlock() {
    blocks++;
  }

  public void recordFoul() {
    fouls++;
  }

  /** #032 E · ⚠ deliberately NOT recordFoul(). */
  public void recordTechnicalFoul() {
    technicalFouls++;
  }

  /** #034 I · ⚠ called IN ADDITION to recordFoul(), never instead of it. */
  public void recordFlagrantTwo() {
    flagrantTwos++;
  }

  public void recordOffensiveRebound() {
    offensiveRebounds++;
  }

  public void recordDefensiveRebound() {
    defensiveRebounds++;
  }

  public void recordAssist() {
    assists++;
  }
}
