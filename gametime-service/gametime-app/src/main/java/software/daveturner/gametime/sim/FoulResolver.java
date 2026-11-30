package software.daveturner.gametime.sim;

import java.util.List;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

@Component
public class FoulResolver {

  private final SimConfig config;

  public FoulResolver(SimConfig config) {
    this.config = config;
  }

  public boolean isFoul(
      ShotType shotType, PlayerGameState shooter, PlayerGameState defender, RandomGenerator rng) {
    return isFoul(shotType, shooter, defender, 1.0, rng);
  }

  // The stopped-shot foul (#030 A1/A2); defensivePressure is the defending coach's lean (#022)
  public boolean isFoul(
      ShotType shotType,
      PlayerGameState shooter,
      PlayerGameState defender,
      double defensivePressure,
      RandomGenerator rng) {
    // foulProne inverted: high = less discipline; fatigue scales both sides (#023 B)
    double effectiveDefense =
        (SimConfig.SCALE_AVG * 2 - defender.getFoulProne()) * defender.fatigueFactor();
    double foulDrawing = shooter.getFoulDrawing() * shooter.fatigueFactor();
    // ⚠ Floor-free: a 0.0 multiplier must stay a true off-switch (#030, engine-traps)
    double contested =
        defensivePressure
            * config.contestProbability(config.baseNoBasketFoul(), foulDrawing, effectiveDefense);
    double prob = config.clampRareProbability(config.foulMultiplier(shotType) * contested);
    return rng.nextDouble() < prob;
  }

  // #029 A1/C · #030 B · ⚠ one shared multiplier table; never add an and-1 table (engine-traps)
  public boolean isAndOne(
      ShotType shotType,
      PlayerGameState shooter,
      PlayerGameState defender,
      double defensivePressure,
      RandomGenerator rng) {
    double effectiveDefense =
        (SimConfig.SCALE_AVG * 2 - defender.getFoulProne()) * defender.fatigueFactor();
    double foulDrawing = shooter.getFoulDrawing() * shooter.fatigueFactor();
    double prob =
        Math.min(
            SimConfig.PROB_CEILING,
            config.foulMultiplier(shotType)
                * defensivePressure
                * config.rareEventProbability(
                    config.andOneBase(),
                    foulDrawing,
                    effectiveDefense,
                    SimConfig.AND_ONE_SENSITIVITY));
    return rng.nextDouble() < prob;
  }

  // #034 A/E · ⚠ no skill inputs, on purpose; one draw per foul (engine-traps)
  public boolean isFlagrant(RandomGenerator rng) {
    return rng.nextDouble() < config.flagrantFoulProbability();
  }

  // #034 E · changes nothing but the ejection
  public boolean isFlagrantTwo(RandomGenerator rng) {
    return rng.nextDouble() < config.flagrantTwoShare();
  }

  // #039 A/C/E/F · ⚠ ends the possession on purpose; rolled only after isFlagrant misses
  public boolean isNonShootingFoul(RandomGenerator rng) {
    return rng.nextDouble() < config.nonShootingFoulShare();
  }

  public boolean isFreeThrowMade(PlayerGameState shooter, RandomGenerator rng) {
    double prob = config.freeThrowProbability(shooter.getFreeThrows());
    return rng.nextDouble() < prob;
  }

  // #028 A2/C · ⚠ RNG order is fixed: roll, then (on a hit) side, then committer
  public ReboundFoul resolveReboundFoul(
      List<PlayerGameState> offense,
      List<PlayerGameState> defense,
      double defensivePressure,
      RandomGenerator rng) {
    double defenseDiscipline = averageEffectiveDiscipline(defense);
    double offenseDrawing = averageFoulDrawing(offense);
    // #028 C · floor-free, with its own sensitivity
    double prob =
        Math.min(
            SimConfig.PROB_CEILING,
            defensivePressure
                * config.rareEventProbability(
                    config.reboundFoulBase(),
                    offenseDrawing,
                    defenseDiscipline,
                    SimConfig.REBOUND_FOUL_SENSITIVITY));
    if (rng.nextDouble() >= prob) {
      return null;
    }

    // Side draw — defense-leaning (raw weights, normalized by their sum).
    double sideTotal = config.reboundFoulDefenseWeight() + config.reboundFoulOffenseWeight();
    boolean offenseCommits = rng.nextDouble() * sideTotal >= config.reboundFoulDefenseWeight();
    ReboundFoul.Side side = offenseCommits ? ReboundFoul.Side.OFFENSE : ReboundFoul.Side.DEFENSE;

    List<PlayerGameState> committingSide = offenseCommits ? offense : defense;
    return new ReboundFoul(side, pickCommitter(committingSide, rng));
  }

  // foulProne-weighted
  PlayerGameState pickCommitter(List<PlayerGameState> players, RandomGenerator rng) {
    double totalWeight = 0;
    for (PlayerGameState p : players) {
      totalWeight += p.getFoulProne() * p.foulKeepProbability();
    }
    double roll = rng.nextDouble() * totalWeight;
    double cumulative = 0;
    for (PlayerGameState p : players) {
      cumulative += p.getFoulProne() * p.foulKeepProbability();
      if (roll < cumulative) {
        return p;
      }
    }
    return players.get(players.size() - 1);
  }

  // isFoul's per-defender discipline, averaged
  private double averageEffectiveDiscipline(List<PlayerGameState> players) {
    double sum = 0;
    for (PlayerGameState p : players) {
      sum += (SimConfig.SCALE_AVG * 2 - p.getFoulProne()) * p.fatigueFactor();
    }
    return players.isEmpty() ? SimConfig.SCALE_AVG : sum / players.size();
  }

  /** §3.10: the five's average fatigue-scaled {@code foulDrawing}. */
  private double averageFoulDrawing(List<PlayerGameState> players) {
    double sum = 0;
    for (PlayerGameState p : players) {
      sum += p.getFoulDrawing() * p.fatigueFactor();
    }
    return players.isEmpty() ? SimConfig.SCALE_AVG : sum / players.size();
  }
}
