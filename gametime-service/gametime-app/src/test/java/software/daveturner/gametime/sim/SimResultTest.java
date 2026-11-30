package software.daveturner.gametime.sim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SimResultTest {

  @Test
  void constructorAndGetters() {
    SimResult r =
        new SimResult(
            "g1",
            "H",
            "A",
            105,
            98,
            4,
            180,
            7800.0,
            94.0,
            100,
            new SubstitutionMix(30, 6, 5, 400, 4, 1, 21, 18, 20, 2),
            new SwapReversals(1, 2, 300.0, 5000.0));
    assertEquals("g1", r.getGameId());
    assertEquals("H", r.getHomeTeamId());
    assertEquals("A", r.getAwayTeamId());
    assertEquals(105, r.getHomeScore());
    assertEquals(98, r.getAwayScore());
    assertEquals(4, r.getPeriods());
    assertEquals(180, r.getTotalEvents());
    assertEquals(7800.0, r.getOnFloorEnergySum());
    assertEquals(94.0, r.getOnFloorFatigueFactorSum());
    assertEquals(100, r.getOnFloorSamples());
    assertEquals(new SubstitutionMix(30, 6, 5, 400, 4, 1, 21, 18, 20, 2), r.getSubstitutionMix());
    assertEquals(new SwapReversals(1, 2, 300.0, 5000.0), r.getSwapReversals());
  }
}
