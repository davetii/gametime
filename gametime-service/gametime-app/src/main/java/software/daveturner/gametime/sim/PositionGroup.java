package software.daveturner.gametime.sim;

import software.daveturner.gametime.model.Player;

import java.util.EnumSet;
import java.util.Set;

/** The three position groups a substitute is matched on (#052 A); a W, SF, F, PF or FC sits in two. */
public enum PositionGroup {
    GUARDS, FORWARDS, BIGS;

    /** The groups a position belongs to; a null position (test fixtures only) belongs to all three. */
    public static Set<PositionGroup> of(Player.PositionEnum position) {
        if (position == null) {
            return EnumSet.allOf(PositionGroup.class);
        }
        return switch (position) {
            case PG, CG, SG -> EnumSet.of(GUARDS);
            case W, SF -> EnumSet.of(GUARDS, FORWARDS);
            case F, PF, FC -> EnumSet.of(FORWARDS, BIGS);
            case C -> EnumSet.of(BIGS);
        };
    }
}
