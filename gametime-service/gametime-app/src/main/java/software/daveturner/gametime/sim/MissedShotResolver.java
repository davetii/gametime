package software.daveturner.gametime.sim;

import java.util.List;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

/**
 * A miss as one four-way outcome (#026). ⚠ OOB is carved off FIRST and skill-free;
 * at the retention cap the outcome family is kept.
 */
@Component
public class MissedShotResolver {

  private final ReboundResolver reboundResolver;
  private final SimConfig config;

  public MissedShotResolver(ReboundResolver reboundResolver, SimConfig config) {
    this.reboundResolver = reboundResolver;
    this.config = config;
  }

  // rebounder is null on the two OOB outcomes (#026 E)
  public record Result(MissedShotOutcome outcome, PlayerGameState rebounder) {}

  // capReached: no offense-retained outcome
  public Result resolve(
      List<PlayerGameState> offense,
      List<PlayerGameState> defense,
      boolean capReached,
      RandomGenerator rng) {
    return resolve(offense, defense, capReached, config.baseOffensiveRebound(), rng);
  }

  // #043 C/D: the free-throw board; only the contest reads the base, the OOB carve stays flat
  public Result resolve(
      List<PlayerGameState> offense,
      List<PlayerGameState> defense,
      boolean capReached,
      double offensiveReboundBase,
      RandomGenerator rng) {
    // 1. OOB first, skill-free (#026 A)
    if (rng.nextDouble() < config.oobTotalWeight()) {
      // 2a. Defense-leaning split; the cap forces OOB_DEFENSE
      double oobTotal = config.oobDefenseWeight() + config.oobOffenseWeight();
      boolean oobOffense = !capReached && rng.nextDouble() * oobTotal >= config.oobDefenseWeight();
      MissedShotOutcome outcome =
          oobOffense ? MissedShotOutcome.OOB_OFFENSE : MissedShotOutcome.OOB_DEFENSE;
      return new Result(outcome, null); // OOB credits no rebounder (E)
    }

    // 2b. Clean rebound remainder — the ONLY branch that runs the skill contest.
    PlayerGameState offRebounder = reboundResolver.pickOffensiveRebounder(offense, rng);
    PlayerGameState defRebounder = reboundResolver.pickDefensiveRebounder(defense, rng);
    boolean offensiveRebound =
        !capReached
            && reboundResolver.isOffensiveRebound(
                offRebounder, defRebounder, offensiveReboundBase, rng);
    if (offensiveRebound) {
      return new Result(MissedShotOutcome.OFFENSIVE_REBOUND, offRebounder);
    }
    return new Result(MissedShotOutcome.DEFENSIVE_REBOUND, defRebounder);
  }
}
