package software.daveturner.gametime.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.daveturner.gametime.sim.PositionGroup.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import software.daveturner.gametime.model.Player.PositionEnum;

class PositionGroupTest {

  @Test
  void eachPositionMapsToItsGroups() {
    assertEquals(EnumSet.of(GUARDS), PositionGroup.of(PositionEnum.PG));
    assertEquals(EnumSet.of(GUARDS), PositionGroup.of(PositionEnum.CG));
    assertEquals(EnumSet.of(GUARDS), PositionGroup.of(PositionEnum.SG));
    assertEquals(EnumSet.of(GUARDS, FORWARDS), PositionGroup.of(PositionEnum.W));
    assertEquals(EnumSet.of(GUARDS, FORWARDS), PositionGroup.of(PositionEnum.SF));
    assertEquals(EnumSet.of(FORWARDS, BIGS), PositionGroup.of(PositionEnum.F));
    assertEquals(EnumSet.of(FORWARDS, BIGS), PositionGroup.of(PositionEnum.PF));
    assertEquals(EnumSet.of(FORWARDS, BIGS), PositionGroup.of(PositionEnum.FC));
    assertEquals(EnumSet.of(BIGS), PositionGroup.of(PositionEnum.C));
  }

  @Test
  void aNullPositionMatchesEveryGroup() {
    assertEquals(EnumSet.allOf(PositionGroup.class), PositionGroup.of(null));
  }
}
