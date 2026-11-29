package software.daveturner.gametime.sim;

/**
 * Closing-window steps for the harness (#055 F), one per step, and how many start with the
 * score within 5 and within 10 points.
 */
public record LateMargins(long steps, long withinFive, long withinTen) {

    public static final LateMargins NONE = new LateMargins(0, 0, 0);

    public static LateMargins of(int margin) {
        int m = Math.abs(margin);
        return new LateMargins(1, m <= 5 ? 1 : 0, m <= 10 ? 1 : 0);
    }

    public LateMargins plus(LateMargins o) {
        return new LateMargins(steps + o.steps, withinFive + o.withinFive, withinTen + o.withinTen);
    }
}
