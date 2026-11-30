package software.daveturner.gametime.sim;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

@Component
public class ShotSelector {

  private final SimConfig config;

  public ShotSelector(SimConfig config) {
    this.config = config;
  }

  // No rebounder: bit-identical to the pre-§3.22 draw
  public PlayerGameState pickShooter(List<PlayerGameState> offensivePlayers, RandomGenerator rng) {
    return pickShooter(offensivePlayers, null, rng);
  }

  // #044 A/H · ⚠ a weight, not a branch; the shot type is not forced; null = no rebounder
  public PlayerGameState pickShooter(
      List<PlayerGameState> offensivePlayers, PlayerGameState rebounder, RandomGenerator rng) {
    double totalWeight = 0;
    for (PlayerGameState p : offensivePlayers) {
      totalWeight += shooterWeight(p, rebounder);
    }
    double roll = rng.nextDouble() * totalWeight;
    double cumulative = 0;
    for (PlayerGameState p : offensivePlayers) {
      cumulative += shooterWeight(p, rebounder);
      if (roll < cumulative) {
        return p;
      }
    }
    return offensivePlayers.get(offensivePlayers.size() - 1);
  }

  // #044 A
  private double shooterWeight(PlayerGameState p, PlayerGameState rebounder) {
    double w = p.offensiveWeight();
    return Objects.equals(p, rebounder) ? w * config.offensiveRebounderShotWeight() : w;
  }

  public ShotType pickShotType(PlayerGameState shooter, RandomGenerator rng) {
    return pickShotType(shooter, 1.0, rng);
  }

  // #040 D · ⚠ THREE × lean, PERIMETER ÷ lean: a per-coach lever, not a 3PA lever (coach.md)
  public ShotType pickShotType(PlayerGameState shooter, double shotMixLean, RandomGenerator rng) {
    ShotType[] types = ShotType.values();
    double totalWeight = 0;
    for (ShotType t : types) {
      totalWeight += leanedWeight(shooter, t, shotMixLean);
    }
    double roll = rng.nextDouble() * totalWeight;
    double cumulative = 0;
    for (ShotType t : types) {
      cumulative += leanedWeight(shooter, t, shotMixLean);
      if (roll < cumulative) {
        return t;
      }
    }
    return types[types.length - 1];
  }

  // #040 D · guarded: the reciprocal would blow up on zero
  private double leanedWeight(PlayerGameState shooter, ShotType type, double shotMixLean) {
    double w = shooter.shotTypeWeight(type);
    if (shotMixLean <= 0) {
      return w;
    }
    return switch (type) {
      case THREE -> w * shotMixLean;
      case PERIMETER -> w / shotMixLean;
      case DRIVE, POST -> w;
    };
  }

  public PlayerGameState pickDefender(List<PlayerGameState> defensivePlayers, RandomGenerator rng) {
    double totalWeight =
        defensivePlayers.stream().mapToDouble(PlayerGameState::getIndividualDefense).sum();
    double roll = rng.nextDouble() * totalWeight;
    double cumulative = 0;
    for (PlayerGameState d : defensivePlayers) {
      cumulative += d.getIndividualDefense();
      if (roll < cumulative) {
        return d;
      }
    }
    return defensivePlayers.get(defensivePlayers.size() - 1);
  }
}
