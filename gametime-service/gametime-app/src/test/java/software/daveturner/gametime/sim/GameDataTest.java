package software.daveturner.gametime.sim;

import org.junit.jupiter.api.Test;
import software.daveturner.gametime.entity.PlayType;

import static org.junit.jupiter.api.Assertions.*;

class GameDataTest {

    private final SimConfig config = SimConfig.baseline();

    @Test
    void onFloorEnergyIsSummedPerPlayerPerPossession() {
        GameData data = new GameData();
        java.util.List<PlayerGameState> five = java.util.List.of(
                TestPlayerFactory.create("a", "T", 10.0), TestPlayerFactory.create("b", "T", 10.0));
        data.addOnFloorEnergy(five);
        data.addOnFloorEnergy(five);
        assertEquals(4, data.getOnFloorSamples());
        assertEquals(4 * SimConfig.MAX_ENERGY, data.getOnFloorEnergySum(), 1e-9);
        assertEquals(4.0, data.getOnFloorFatigueFactorSum(), 1e-9, "a full tank is a factor of 1.0");
    }

    @Test
    void substitutionMixCountsFallbacksCrossGroupSwapsAndFloorsWithoutAGuardOrABig() {
        PlayerGameState guard = positioned("g", software.daveturner.gametime.model.Player.PositionEnum.PG);
        PlayerGameState wing = positioned("w", software.daveturner.gametime.model.Player.PositionEnum.W);
        PlayerGameState big = positioned("c", software.daveturner.gametime.model.Player.PositionEnum.C);
        GameData data = new GameData();
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(guard, wing, PossessionEngine.FATIGUE_OUTCOME, false)), false, 0.0, 14.4);
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(guard, big, PossessionEngine.FOULED_OUT_OUTCOME, true)), false, 0.0, 14.4);
        data.addLineup(java.util.List.of(guard, wing), false);
        data.addLineup(java.util.List.of(big, big), false);
        data.addLineup(java.util.List.of(wing, wing), false);
        assertEquals(new SubstitutionMix(2, 1, 1, 3, 1, 2, 2, 0, 0, 0), data.getSubstitutionMix());
    }

    @Test
    void subMomentsCountTeamStepsWithASubAndGroupedSubsCountOnlyStepsWithTwoOrMore() {
        PlayerGameState guard = positioned("g", software.daveturner.gametime.model.Player.PositionEnum.PG);
        PlayerGameState wing = positioned("w", software.daveturner.gametime.model.Player.PositionEnum.W);
        RotationState.Swap swap = new RotationState.Swap(guard, wing, PossessionEngine.FATIGUE_OUTCOME, false);
        GameData data = new GameData();
        data.addSwaps("T", java.util.List.of(), false, 0.0, 14.4);
        data.addSwaps("T", java.util.List.of(swap), false, 0.0, 14.4);
        data.addSwaps("T", java.util.List.of(swap, swap, swap), true, 0.0, 14.4);
        data.addSwaps("T", java.util.List.of(), true, 0.0, 14.4);
        data.addLineup(java.util.List.of(guard), true);
        data.addLineup(java.util.List.of(guard), false);
        SubstitutionMix mix = data.getSubstitutionMix();
        assertEquals(4, mix.subs());
        assertEquals(2, mix.moments(), "an empty step is not a moment");
        assertEquals(3, mix.groupedSubs(), "only the three-sub step is grouped");
        assertEquals(1, mix.closingMoments());
        assertEquals(1, mix.closingSteps());
        assertEquals(2, mix.steps());
    }

    @Test
    void aSwapUndoneWithinSixtySecondsIsAReversalCountedWhereTheSecondFalls() {
        PlayerGameState a = positioned("a", software.daveturner.gametime.model.Player.PositionEnum.PG);
        PlayerGameState b = positioned("b", software.daveturner.gametime.model.Player.PositionEnum.PG);
        GameData data = new GameData();
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(a, b, PossessionEngine.DEFENSIVE_SWAP_OUTCOME, false)), false, 2000.0, 14.4);
        data.addSwaps("U", java.util.List.of(new RotationState.Swap(b, a, PossessionEngine.FATIGUE_OUTCOME, false)), true, 2010.0, 14.4);
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(b, a, PossessionEngine.OFFENSIVE_SWAP_OUTCOME, false)), true, 2060.0, 14.4);
        assertEquals(new SwapReversals(1, 0, 28.8, 14.4), data.getSwapReversals(),
                "60 s on the same team counts, in the window; the other team's swap does not");
    }

    @Test
    void aSwapUndoneAfterSixtySecondsOrInTheSameDirectionIsNotAReversal() {
        PlayerGameState a = positioned("a", software.daveturner.gametime.model.Player.PositionEnum.PG);
        PlayerGameState b = positioned("b", software.daveturner.gametime.model.Player.PositionEnum.PG);
        GameData data = new GameData();
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(a, b, PossessionEngine.FATIGUE_OUTCOME, false)), false, 0.0, 14.4);
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(a, b, PossessionEngine.FATIGUE_OUTCOME, false)), false, 14.4, 14.4);
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(b, a, PossessionEngine.FATIGUE_OUTCOME, false)), false, 70.0, 14.4);
        assertEquals(1, data.getSwapReversals().elsewhere(), "only the second A-for-B is within 60 s of the B-for-A");
        assertEquals(0, data.getSwapReversals().late());
        data.addSwaps("T", java.util.List.of(new RotationState.Swap(a, b, PossessionEngine.FATIGUE_OUTCOME, false)), false, 200.0, 14.4);
        assertEquals(1, data.getSwapReversals().elsewhere(), "130 s later is not a reversal");
    }

    @Test
    void closingMarginsBucketByAbsoluteMarginOnePerStep() {
        GameData data = new GameData();
        for (int margin : new int[]{0, 5, -5, 6, -10, 11, -11}) {
            data.addClosingMargin(margin);
        }
        assertEquals(new LateMargins(7, 3, 5), data.getLateMargins());
        assertEquals(LateMargins.NONE, new GameData().getLateMargins());
    }

    @Test
    void lateMarginsAdd() {
        assertEquals(new LateMargins(3, 1, 2), LateMargins.of(3).plus(LateMargins.of(-8)).plus(LateMargins.of(12)));
    }

    @Test
    void swapReversalsAdd() {
        assertEquals(new SwapReversals(3, 5, 7.0, 9.0),
                new SwapReversals(1, 2, 3.0, 4.0).plus(new SwapReversals(2, 3, 4.0, 5.0)));
        assertEquals(new SwapReversals(1, 2, 3.0, 4.0), SwapReversals.NONE.plus(new SwapReversals(1, 2, 3.0, 4.0)));
    }

    private static PlayerGameState positioned(String id, software.daveturner.gametime.model.Player.PositionEnum position) {
        return TestPlayerFactory.createRotationPlayer(id, "T", 10.0, null, null, 10, 10, position);
    }

    @Test
    void addScoreTracksHomeAndAway() {
        GameData data = new GameData();
        data.setHomeTeamId("H");
        data.setAwayTeamId("A");

        data.addScore("H", 2);
        data.addScore("H", 3);
        data.addScore("A", 2);

        assertEquals(5, data.getHomeScore());
        assertEquals(2, data.getAwayScore());
    }

    @Test
    void addEventAccumulatesEvents() {
        GameData data = new GameData();
        data.addEvent("H", "A", 1, 1, PlayType.SHOT, "MADE_2PT_DRIVE", "p1");
        data.addEvent("A", "H", 1, 2, PlayType.TURNOVER, "STOLEN", "p2");

        assertEquals(2, data.getEvents().size());
        assertEquals(PlayType.SHOT, data.getEvents().get(0).playType());
        assertEquals(PlayType.TURNOVER, data.getEvents().get(1).playType());
    }

    @Test
    void periodsGetterAndSetter() {
        GameData data = new GameData();
        data.setPeriods(5);
        assertEquals(5, data.getPeriods());
    }

    @Test
    void teamIdGettersAndSetters() {
        GameData data = new GameData();
        data.setHomeTeamId("BOS");
        data.setAwayTeamId("LA");
        assertEquals("BOS", data.getHomeTeamId());
        assertEquals("LA", data.getAwayTeamId());
    }

    // ---------- §3.10: the derived penalty predicate (decisions.md #028 A1) ----------

    /** Add one FOUL committed by {@code teamId} in {@code period}. */
    private void addFoul(GameData data, String teamId, int period, String outcome) {
        data.addEvent("H", "A", period, 1, PlayType.FOUL, outcome, "p1", null, teamId);
    }

    @Test
    void committingTeamIdIsCarriedOnTheEvent() {
        GameData data = new GameData();
        addFoul(data, "H", 1, "SHOOTING_FOUL");
        assertEquals("H", data.getEvents().get(0).committingTeamId());
    }

    @Test
    void committingTeamIdIsNullOnTheShorterOverloads() {
        GameData data = new GameData();
        data.addEvent("H", "A", 1, 1, PlayType.SHOT, "MADE_3PT", "p1");
        data.addEvent("H", "A", 1, 2, PlayType.SHOT, "MADE_3PT", "p1", "p2");
        assertNull(data.getEvents().get(0).committingTeamId());
        assertNull(data.getEvents().get(1).committingTeamId());
    }

    @Test
    void notInBonusBelowTheThreshold() {
        GameData data = new GameData();
        for (int i = 0; i < config.bonusFoulsPerPeriod() - 1; i++) {
            addFoul(data, "H", 1, "SHOOTING_FOUL");
        }
        assertEquals(config.bonusFoulsPerPeriod() - 1, data.periodFoulCount("H", 1));
        assertFalse(data.isInBonus("H", 1, config), "One foul short of the limit is NOT the bonus");
    }

    @Test
    void theNthFoulItselfPutsTheTeamInTheBonus() {
        // EMIT-THEN-COUNT (#028 A1, the crux): the foul that REACHES the threshold
        // is the one that awards — "in the bonus" means the count HAS reached the
        // limit, so the predicate is >= and the current foul is already in the log.
        GameData data = new GameData();
        for (int i = 0; i < config.bonusFoulsPerPeriod() - 1; i++) {
            addFoul(data, "H", 1, "SHOOTING_FOUL");
        }
        assertFalse(data.isInBonus("H", 1, config));

        addFoul(data, "H", 1, "REBOUNDING_FOUL_DEFENSE"); // the Nth
        assertTrue(data.isInBonus("H", 1, config),
                "The Nth foul must itself put the team in the bonus (emit-then-count)");
    }

    @Test
    void staysInBonusAboveTheThreshold() {
        GameData data = new GameData();
        for (int i = 0; i < config.bonusFoulsPerPeriod() + 3; i++) {
            addFoul(data, "H", 1, "SHOOTING_FOUL");
        }
        assertTrue(data.isInBonus("H", 1, config));
    }

    @Test
    void bothFoulTypesCountTowardOneUnifiedTally() {
        // #028 A1: all fouls count — shooting AND rebounding, not split per type.
        GameData data = new GameData();
        addFoul(data, "H", 1, "SHOOTING_FOUL");
        addFoul(data, "H", 1, "REBOUNDING_FOUL_DEFENSE");
        addFoul(data, "H", 1, "REBOUNDING_FOUL_OFFENSE");
        assertEquals(3, data.periodFoulCount("H", 1));
    }

    @Test
    void foulsAreGroupedByCommittingTeamNotPossessionOrientation() {
        // The whole reason committing_team_id exists (#028 A2/D): an offensive
        // over-the-back is committed by the OFFENSE, so grouping by offense/defense
        // orientation would attribute it to the wrong team.
        GameData data = new GameData();
        addFoul(data, "H", 1, "REBOUNDING_FOUL_DEFENSE");
        addFoul(data, "A", 1, "REBOUNDING_FOUL_OFFENSE");
        addFoul(data, "A", 1, "SHOOTING_FOUL");

        assertEquals(1, data.periodFoulCount("H", 1));
        assertEquals(2, data.periodFoulCount("A", 1));
    }

    @Test
    void onlyFoulsInTheSamePeriodCount() {
        // No reset logic exists BECAUSE the predicate filters by period (#028 A1).
        GameData data = new GameData();
        for (int i = 0; i < config.bonusFoulsPerPeriod(); i++) {
            addFoul(data, "H", 1, "SHOOTING_FOUL");
        }
        assertTrue(data.isInBonus("H", 1, config));
        assertFalse(data.isInBonus("H", 2, config),
                "A new period starts clean with no reset logic — the filter does it");
        assertEquals(0, data.periodFoulCount("H", 2));
    }

    @Test
    void nonFoulEventsNeverCountTowardThePenalty() {
        GameData data = new GameData();
        for (int i = 0; i < 10; i++) {
            data.addEvent("H", "A", 1, i, PlayType.TURNOVER, "OFFENSIVE_FOUL", "p1",
                    null, "H");
        }
        assertEquals(0, data.periodFoulCount("H", 1),
                "A TURNOVER with an OFFENSIVE_FOUL cause is not a FOUL event (#027 B)");
        assertFalse(data.isInBonus("H", 1, config));
    }

    @Test
    void foulsWithNoCommittingTeamAreIgnored() {
        GameData data = new GameData();
        data.addEvent("H", "A", 1, 1, PlayType.FOUL, "SHOOTING_FOUL", "p1");
        assertEquals(0, data.periodFoulCount("H", 1));
    }

    // ---------- §3.14a: technicals are excluded from the bonus (#032 E) ----------

    /**
     * #032 E — #028 A1's FIRST outcome-aware exclusion. A technical does not put a
     * team in the penalty, so it must not reach the period tally at all.
     */
    @Test
    void technicalFoulsDoNotCountTowardThePeriodFoulTally() {
        GameData data = new GameData();
        for (int i = 0; i < config.bonusFoulsPerPeriod(); i++) {
            data.addEvent("H", "A", 1, i, PlayType.FOUL,
                    GameData.TECHNICAL_FOUL_OUTCOME, "p1", null, "H");
        }
        assertEquals(0, data.periodFoulCount("H", 1),
                "Technicals are excluded from the personal-foul tally (#032 E)");
        assertFalse(data.isInBonus("H", 1, config),
                "A team cannot be put in the penalty by technicals alone");
    }

    /**
     * The exclusion must be surgical: technicals interleaved with real fouls neither
     * add to nor subtract from the tally the penalty is derived from.
     */
    @Test
    void technicalsDoNotDisturbTheBonusThresholdReachedByPersonalFouls() {
        GameData data = new GameData();
        int seq = 0;
        for (int i = 0; i < config.bonusFoulsPerPeriod() - 1; i++) {
            data.addEvent("H", "A", 1, seq++, PlayType.FOUL, "SHOOTING_FOUL", "p1", null, "H");
            data.addEvent("H", "A", 1, seq++, PlayType.FOUL,
                    GameData.TECHNICAL_FOUL_OUTCOME, "p2", null, "H");
        }
        assertFalse(data.isInBonus("H", 1, config),
                "One personal foul short of the limit — the technicals must not close the gap");

        data.addEvent("H", "A", 1, seq, PlayType.FOUL, "SHOOTING_FOUL", "p1", null, "H");
        assertTrue(data.isInBonus("H", 1, config),
                "The Nth PERSONAL foul still puts the team in the penalty");
        assertEquals(config.bonusFoulsPerPeriod(), data.periodFoulCount("H", 1));
    }
    @Test
    void addPossessionCountsEachSideSeparately() {
        GameData data = new GameData();
        data.setHomeTeamId("H");
        data.setAwayTeamId("A");
        data.addPossession("H");
        data.addPossession("H");
        data.addPossession("A");
        assertEquals(2, data.getHomePossessions());
        assertEquals(1, data.getAwayPossessions());
    }

}
