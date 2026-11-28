package software.daveturner.gametime.sim;

/**
 * Who came in and what the floor held, for the harness (#052 G): subs made, those from
 * the no-match fallback, those between players sharing no group, and rotation steps
 * per team with no guard or no big on the floor.
 */
public record SubstitutionMix(long subs, long fallbacks, long crossGroup,
                              long steps, long noGuardSteps, long noBigSteps) {

    public static final SubstitutionMix NONE = new SubstitutionMix(0, 0, 0, 0, 0, 0);

    public SubstitutionMix plus(SubstitutionMix o) {
        return new SubstitutionMix(subs + o.subs, fallbacks + o.fallbacks, crossGroup + o.crossGroup,
                steps + o.steps, noGuardSteps + o.noGuardSteps, noBigSteps + o.noBigSteps);
    }
}
