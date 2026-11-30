package software.daveturner.gametime.sim;

import java.util.List;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

@Component
public class TurnoverResolver {

  private final SimConfig config;

  public TurnoverResolver(SimConfig config) {
    this.config = config;
  }

  public boolean isTurnover(
      PlayerGameState ballHandler, List<PlayerGameState> defenders, RandomGenerator rng) {
    return isTurnover(ballHandler, defenders, 1.0, rng);
  }

  // defensivePressure: the defending coach's lean (#022); floor-free since #048
  public boolean isTurnover(
      PlayerGameState ballHandler,
      List<PlayerGameState> defenders,
      double defensivePressure,
      RandomGenerator rng) {
    // Fatigue scales both sides (#023 B)
    double avgDefense =
        defenders.stream()
            .mapToDouble(
                d -> (d.getStealing() + d.getIndividualDefense()) / 2.0 * d.fatigueFactor())
            .average()
            .orElse(SimConfig.SCALE_AVG);
    double ballSecurity = ballHandler.getBallSecurity() * ballHandler.fatigueFactor();
    double prob = config.turnoverProbability(avgDefense, ballSecurity, defensivePressure);
    return rng.nextDouble() < prob;
  }

  // #027 A/C · ⚠ runs only after isTurnover fires: moves the mix, never the count
  public TurnoverCause pickCause(
      PlayerGameState ballHandler,
      double teamOffense,
      double defensivePressure,
      RandomGenerator rng) {
    TurnoverCause[] causes = TurnoverCause.values();
    double[] weights = new double[causes.length];
    double total = 0;
    for (int i = 0; i < causes.length; i++) {
      double w = causeWeight(causes[i], ballHandler.getAcumen(), teamOffense, defensivePressure);
      weights[i] = w;
      total += w;
    }
    double roll = rng.nextDouble() * total;
    double cumulative = 0;
    for (int i = 0; i < causes.length; i++) {
      cumulative += weights[i];
      if (roll < cumulative) {
        return causes[i];
      }
    }
    return causes[causes.length - 1];
  }

  // #027 C · the flat tier base, times a floored lean on the leaned causes
  private double causeWeight(
      TurnoverCause cause, double acumen, double teamOffense, double defensivePressure) {
    return switch (cause) {
      case STOLEN -> config.toWeightStolen();
      // ↑ as ball-handler acumen falls and as the defending scheme pressures more
      case SHOT_CLOCK_VIOLATION ->
          config.toWeightShotClock()
              * config.turnoverCauseLean(SimConfig.SCALE_AVG - acumen)
              * defensivePressure;
      // ↑ as the offense's teamOffense falls below 10
      case OFFENSIVE_FOUL ->
          config.toWeightOffensiveFoul()
              * config.turnoverCauseLean(SimConfig.SCALE_AVG - teamOffense);
      case BAD_PASS ->
          config.toWeightBadPass() * config.turnoverCauseLean(SimConfig.SCALE_AVG - teamOffense);
      case TRAVELLING -> config.toWeightTravelling();
      case DOUBLE_DRIBBLE -> config.toWeightDoubleDribble();
      case LOST_BALL_OUT_OF_BOUNDS -> config.toWeightLostBallOob();
      case THREE_SECONDS_VIOLATION -> config.toWeightThreeSeconds();
      case EIGHT_SECONDS_BACKCOURT_VIOLATION -> config.toWeightEightSecondsBackcourt();
      case OVER_AND_BACK -> config.toWeightOverAndBack();
    };
  }

  public PlayerGameState pickStealer(List<PlayerGameState> defenders, RandomGenerator rng) {
    double totalWeight = defenders.stream().mapToDouble(PlayerGameState::getStealing).sum();
    double roll = rng.nextDouble() * totalWeight;
    double cumulative = 0;
    for (PlayerGameState d : defenders) {
      cumulative += d.getStealing();
      if (roll < cumulative) {
        return d;
      }
    }
    return defenders.get(defenders.size() - 1);
  }
}
