package software.daveturner.gametime.sim;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;
import software.daveturner.gametime.entity.*;
import software.daveturner.gametime.repo.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class GameSimulatorIntegrationTest {

    private static final LocalDateTime PINNED = LocalDateTime.of(2026, 11, 5, 19, 30);

    @TestConfiguration
    static class PinnedClock {
        @Bean
        @Primary
        Clock pinnedClock() {
            return Clock.fixed(Instant.parse("2026-11-05T19:30:00Z"), ZoneOffset.UTC);
        }
    }

    private final SimConfig config = SimConfig.baseline();

    @Autowired
    GameSimulator simulator;

    @Autowired
    GameRepo gameRepo;

    @Autowired
    GameEventRepo gameEventRepo;

    @Autowired
    BoxScoreRepo boxScoreRepo;

    @Autowired
    PlayerTeamRepo playerTeamRepo;

    @Test
    void simulateProducesPersistedGameWithFinalStatus() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        assertNotNull(result.getGameId());
        assertEquals("BOS", result.getHomeTeamId());
        assertEquals("LA", result.getAwayTeamId());
        assertTrue(result.getHomeScore() >= 0);
        assertTrue(result.getAwayScore() >= 0);
        assertTrue(result.getTotalEvents() > 0);

        GameEntity game = gameRepo.findById(result.getGameId()).orElseThrow();
        assertEquals(GameStatus.FINAL, game.getStatus());
        assertEquals(result.getHomeScore(), game.getHomeScore());
        assertEquals(result.getAwayScore(), game.getAwayScore());
    }

    @Test
    void simulateProducesEventsInSequenceOrder() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        assertFalse(events.isEmpty());

        int prevSeq = 0;
        for (GameEventEntity e : events) {
            assertTrue(e.getSequence() > prevSeq);
            prevSeq = e.getSequence();
            assertNotNull(e.getPlayType());
            assertNotNull(e.getOutcome());
            assertNotNull(e.getOffenseTeamId());
            assertNotNull(e.getDefenseTeamId());
        }
    }

    @Test
    void simulateProducesBoxScoresThatReconcileWithEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        // §3.5: bench players who checked in also get box-score rows, so there are
        // now more than 10 (but at least the 10 starters).
        assertTrue(boxScores.size() >= 10,
                "At least 10 box scores (5 starters/team); benches add more: " + boxScores.size());

        int totalBoxPoints = boxScores.stream().mapToInt(BoxScoreEntity::getPoints).sum();
        int totalEventPoints = events.stream().mapToInt(this::pointsFromEntity).sum();
        assertEquals(totalEventPoints, totalBoxPoints, "Box score points must reconcile with events");
        assertEquals(result.getHomeScore() + result.getAwayScore(), totalBoxPoints);
    }

    @Test
    void simulateIsDeterministic() {
        SimResult r1 = simulator.simulate("CHI", "NY", 123L, 25);
        SimResult r2 = simulator.simulate("CHI", "NY", 123L, 25);

        assertEquals(r1.getHomeScore(), r2.getHomeScore());
        assertEquals(r1.getAwayScore(), r2.getAwayScore());
        assertEquals(r1.getPeriods(), r2.getPeriods());
        assertEquals(r1.getTotalEvents(), r2.getTotalEvents());
    }

    @Test
    void simulateDifferentSeedsDifferentResults() {
        SimResult r1 = simulator.simulate("MIA", "PHI", 100L, 25);
        SimResult r2 = simulator.simulate("MIA", "PHI", 200L, 25);

        boolean anyDiff = r1.getHomeScore() != r2.getHomeScore()
                || r1.getAwayScore() != r2.getAwayScore()
                || r1.getTotalEvents() != r2.getTotalEvents();
        assertTrue(anyDiff, "Different seeds should produce different games");
    }

    @Test
    void simulateProducesBelivableScore() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        // Plausibility bound (not a calibration gate — the harness guards the mean,
        // which sits ~113/team). A strong offensive team on a hot seed can top 160.
        assertTrue(result.getHomeScore() >= 50 && result.getHomeScore() <= 175,
                "Home score: " + result.getHomeScore());
        assertTrue(result.getAwayScore() >= 50 && result.getAwayScore() <= 175,
                "Away score: " + result.getAwayScore());
    }

    @Test
    void simulateProducesNonZeroRebounds() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        int totalOff = boxScores.stream().mapToInt(BoxScoreEntity::getOffensiveRebounds).sum();
        int totalDef = boxScores.stream().mapToInt(BoxScoreEntity::getDefensiveRebounds).sum();

        assertTrue(totalOff + totalDef > 0,
                "§3.3: box-score rebounds must no longer be all zeros");
        // Every missed shot is rebounded, so defensive rebounds should be common.
        assertTrue(totalDef > 0, "Should record defensive rebounds");
    }

    @Test
    void simulateReboundsReconcileWithReboundEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        long offReboundEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.REBOUND
                        && "OFFENSIVE".equals(e.getOutcome()))
                .count();
        long defReboundEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.REBOUND
                        && "DEFENSIVE".equals(e.getOutcome()))
                .count();

        int boxOff = boxScores.stream().mapToInt(BoxScoreEntity::getOffensiveRebounds).sum();
        int boxDef = boxScores.stream().mapToInt(BoxScoreEntity::getDefensiveRebounds).sum();

        assertEquals(offReboundEvents, boxOff,
                "Offensive rebound box totals must match OFFENSIVE rebound events");
        assertEquals(defReboundEvents, boxDef,
                "Defensive rebound box totals must match DEFENSIVE rebound events");
    }

    @Test
    void simulateOutOfBoundsEventsExistAndAreExcludedFromReboundReconciliation() {
        // §3.8 (decisions.md #026 E): a missed shot can leave the court OOB — a
        // REBOUND-PlayType event with an OUT_OF_BOUNDS_* outcome that credits NO
        // rebounder. Such events must exist AND must be excluded from the shipped
        // rebound reconciliation invariant (which exact-matches OFFENSIVE/DEFENSIVE),
        // so the box-score rebound totals still reconcile with only the true rebounds.
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        List<GameEventEntity> oobEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.REBOUND
                        && e.getOutcome() != null
                        && e.getOutcome().startsWith("OUT_OF_BOUNDS"))
                .toList();
        assertFalse(oobEvents.isEmpty(),
                "§3.8: a full game should emit OUT_OF_BOUNDS rebound events");
        for (GameEventEntity e : oobEvents) {
            assertNull(e.getPrimaryPlayerId(), "OOB credits no rebounder: " + e.getOutcome());
        }

        long offReboundEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.REBOUND
                        && "OFFENSIVE".equals(e.getOutcome()))
                .count();
        long defReboundEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.REBOUND
                        && "DEFENSIVE".equals(e.getOutcome()))
                .count();
        int boxOff = boxScores.stream().mapToInt(BoxScoreEntity::getOffensiveRebounds).sum();
        int boxDef = boxScores.stream().mapToInt(BoxScoreEntity::getDefensiveRebounds).sum();

        assertEquals(offReboundEvents, boxOff,
                "OOB present, offensive rebound totals still reconcile (OOB excluded)");
        assertEquals(defReboundEvents, boxDef,
                "OOB present, defensive rebound totals still reconcile (OOB excluded)");
    }

    @Test
    void simulateProducesNonZeroAssists() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        int totalAssists = boxScores.stream().mapToInt(BoxScoreEntity::getAssists).sum();

        assertTrue(totalAssists > 0,
                "§3.4: box-score assists must no longer be all zeros");
    }

    @Test
    void simulateAssistsReconcileWithAssistedShotEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        // Every assisted-SHOT event carries an assister; box-score assists must
        // equal that count (decisions.md #022/#020 — events are the source of truth).
        long assistedShotEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.SHOT && e.getAssistPlayerId() != null)
                .count();
        int boxAssists = boxScores.stream().mapToInt(BoxScoreEntity::getAssists).sum();

        assertEquals(assistedShotEvents, boxAssists,
                "Box-score assists must reconcile with assisted SHOT events");

        // Assisters are only ever stamped on made field goals.
        for (GameEventEntity e : events) {
            if (e.getAssistPlayerId() != null) {
                assertEquals(PlayType.SHOT, e.getPlayType());
                assertTrue(e.getOutcome().startsWith("MADE"),
                        "Only made shots carry an assister");
            }
        }
    }

    // --- §3.5 minutes / fatigue / substitution (decisions.md #023) ---

    @Test
    void benchPlayersAppearInBoxScores() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        // BOS and LA both carry benches, so more than the 10 starters play.
        assertTrue(boxScores.size() > 10,
                "§3.5: bench players who checked in get box-score rows: " + boxScores.size());
    }

    @Test
    void teamMinutesSumToFiveTimesGameMinutes() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        GameEntity game = gameRepo.findById(result.getGameId()).orElseThrow();

        int gameMinutes = SimConfig.PERIODS * SimConfig.MINUTES_PER_PERIOD
                + Math.max(0, game.getPeriods() - SimConfig.PERIODS) * SimConfig.OT_MINUTES;

        // Both teams are 5-on-the-floor every possession, so all box-score minutes
        // sum to 10 × game minutes (5 per team). Per-player integer rounding can
        // drift a couple of minutes off the exact total.
        int totalMinutes = boxScores.stream().mapToInt(BoxScoreEntity::getMinutes).sum();
        assertEquals(10 * gameMinutes, totalMinutes, 8,
                "All box-score minutes should sum to ~10 × game minutes (5 per team)");
    }

    @Test
    void everyPlayerWithAMinuteHasAPositiveShare() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        for (BoxScoreEntity b : boxScores) {
            // Every persisted row belongs to a player who took the floor.
            assertTrue(b.getMinutes() >= 0, "minutes are non-negative");
        }
        // At least the starters log real minutes.
        long withMinutes = boxScores.stream().filter(b -> b.getMinutes() > 0).count();
        assertTrue(withMinutes >= 10, "at least the 10 starters log minutes: " + withMinutes);
    }

    @Test
    void noOnFloorPlayerExceedsFoulOutLimit() {
        // A foul-out must actually remove a player: no box score should show a
        // player who kept accumulating minutes past FOUL_OUT_LIMIT fouls. (Fouls
        // can equal the limit — that's the DQ threshold — but a fouled-out player
        // stops playing, so their minutes are bounded well under a full game.)
        for (long seed : new long[]{1L, 7L, 42L, 99L, 123L}) {
            SimResult result = simulator.simulate("BOS", "LA", seed, 25);
            List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
            GameEntity game = gameRepo.findById(result.getGameId()).orElseThrow();
            int gameMinutes = SimConfig.PERIODS * SimConfig.MINUTES_PER_PERIOD
                    + Math.max(0, game.getPeriods() - SimConfig.PERIODS) * SimConfig.OT_MINUTES;
            for (BoxScoreEntity b : boxScores) {
                assertTrue(b.getFouls() <= config.foulOutLimit(),
                        "fouls never exceed the DQ limit (seed " + seed + ")");
                if (b.getFouls() >= config.foulOutLimit()) {
                    assertTrue(b.getMinutes() < gameMinutes,
                            "a fouled-out player cannot log a full game (seed " + seed + ")");
                }
            }
        }
    }

    // --- §3.7 blocked shots (decisions.md #025) ---

    @Test
    void simulateProducesNonZeroBlocks() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());
        int totalBlocks = boxScores.stream().mapToInt(BoxScoreEntity::getBlocks).sum();

        assertTrue(totalBlocks > 0,
                "§3.7: box-score blocks must no longer be hardcoded 0");
    }

    @Test
    void simulateBlocksReconcileWithBlockedShotEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);

        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        // Reconciliation invariant (#025 F, extends #020/#022): count of SHOT events
        // with outcome LIKE 'BLOCKED%' == sum of BoxScore.blocks (events are the
        // source of truth). A block is a field-goal outcome mirroring how a steal is
        // a turnover outcome.
        long blockedShotEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.SHOT
                        && e.getOutcome().startsWith("BLOCKED"))
                .count();
        int boxBlocks = boxScores.stream().mapToInt(BoxScoreEntity::getBlocks).sum();

        assertEquals(blockedShotEvents, boxBlocks,
                "Box-score blocks must reconcile with BLOCKED SHOT events");

        // A blocked shot is a SHOT that is neither made nor assisted, and it counts
        // as a field-goal attempt (F1/F3/F4).
        for (GameEventEntity e : events) {
            if (e.getPlayType() == PlayType.SHOT && e.getOutcome().startsWith("BLOCKED")) {
                assertNull(e.getAssistPlayerId(), "a blocked shot carries no assister");
                assertFalse(e.getOutcome().startsWith("MADE"), "a block is never a make");
            }
        }
    }

    @Test
    void committingTeamIdPersistsAndRoundTripsForEveryFoul() {
        // §3.10 (#028 D): the one schema change must actually survive the H2 write/
        // read cycle — a nullable column that silently dropped its value would break
        // the penalty derivation without failing anything else.
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());

        List<GameEventEntity> fouls = events.stream()
                .filter(e -> e.getPlayType() == PlayType.FOUL).toList();
        assertFalse(fouls.isEmpty(), "A full game should persist FOUL events");

        for (GameEventEntity foul : fouls) {
            assertNotNull(foul.getCommittingTeamId(),
                    "Every persisted FOUL must carry a committing team: " + foul.getOutcome());
            assertTrue(foul.getCommittingTeamId().equals(foul.getOffenseTeamId())
                            || foul.getCommittingTeamId().equals(foul.getDefenseTeamId()),
                    "The committing team must be one of the two teams on the floor");
            if ("SHOOTING_FOUL".equals(foul.getOutcome())) {
                assertEquals(foul.getDefenseTeamId(), foul.getCommittingTeamId(),
                        "A shooting foul is always committed by the defense");
            }
            if ("REBOUNDING_FOUL_OFFENSE".equals(foul.getOutcome())) {
                assertEquals(foul.getOffenseTeamId(), foul.getCommittingTeamId(),
                        "An over-the-back is committed by the OFFENSE (#028 A2)");
            }
            if ("REBOUNDING_FOUL_DEFENSE".equals(foul.getOutcome())) {
                assertEquals(foul.getDefenseTeamId(), foul.getCommittingTeamId());
            }
        }
    }

    @Test
    void onlyFoulAndCheckEventsCarryACommittingTeam() {
        // FOUL names the committer's team; CHECK_IN/CHECK_OUT the player's (#050 D). Null elsewhere.
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());

        Set<PlayType> carriers = EnumSet.of(PlayType.FOUL, PlayType.CHECK_IN, PlayType.CHECK_OUT);
        for (GameEventEntity e : events) {
            if (carriers.contains(e.getPlayType())) {
                assertNotNull(e.getCommittingTeamId(), "missing on " + e.getPlayType());
            } else {
                assertNull(e.getCommittingTeamId(),
                        "Only FOUL and check events carry a committing team, saw it on " + e.getPlayType());
            }
        }
        assertTrue(events.stream().anyMatch(e -> e.getPlayType() == PlayType.CHECK_OUT),
                "precondition: the game must have a substitution");
    }

    @Test
    void bonusFreeThrowsScoreForTheFouledTeamAndStillReconcile() {
        // §3.10's reconciliation invariant: bonus FTs are new points, so the
        // points-vs-event-log identity (#020) must still hold with them in.
        SimResult result = simulator.simulate("CHI", "NY", 7L, 40);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        // There should be at least one rebounding foul at this length, and the
        // FT/points identity must survive it.
        long reboundingFouls = events.stream()
                .filter(e -> e.getPlayType() == PlayType.FOUL
                        && e.getOutcome().startsWith("REBOUNDING_FOUL"))
                .count();
        assertTrue(reboundingFouls > 0, "Expected rebounding fouls in a 40-possession game");

        int totalBoxPoints = boxScores.stream().mapToInt(BoxScoreEntity::getPoints).sum();
        int totalEventPoints = events.stream().mapToInt(this::pointsFromEntity).sum();
        assertEquals(totalEventPoints, totalBoxPoints,
                "Points must still reconcile with the event log once bonus FTs exist");
        assertEquals(result.getHomeScore() + result.getAwayScore(), totalBoxPoints);
    }

    @Test
    void everyReboundingFoulIncrementsAPlayerFoulCount() {
        // The rebounding foul feeds the per-player fouls counter (foul-outs, #023 F)
        // exactly like a shooting foul — no new box-score counter (#028 scope).
        //
        // §3.14a (#032 E): TECHNICAL_FOUL events are EXCLUDED from this reconciliation,
        // and that exclusion is the point rather than an inconvenience. A technical
        // emits a FOUL event (so the event log and committingTeamId stay uniform) but
        // is counted on a SEPARATE PlayerGameState.technicalFouls counter and never
        // touches getFouls() — because it does not count toward the six-foul limit.
        // So the identity is "box-score fouls == PERSONAL foul events", and a
        // technical leaking back into getFouls() would show up here as the failure it
        // should be.
        SimResult result = simulator.simulate("CHI", "NY", 7L, 40);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        long personalFoulEvents = events.stream()
                .filter(e -> e.getPlayType() == PlayType.FOUL)
                .filter(e -> e.getPrimaryPlayerId() != null)
                .filter(e -> !GameData.TECHNICAL_FOUL_OUTCOME.equals(e.getOutcome()))
                .count();
        int boxFouls = boxScores.stream().mapToInt(b -> b.getFouls() == null ? 0 : b.getFouls()).sum();
        assertEquals(personalFoulEvents, boxFouls,
                "Box-score fouls must reconcile with PERSONAL FOUL events "
                        + "(technicals are counted separately — #032 E)");
    }

    /**
     * §3.14a (#032 E, surfaced by #033): the technicals counter reaches the PERSISTED
     * box score, and reconciles exactly with the TECHNICAL_FOUL events — the same
     * events-are-the-source-of-truth check (#020) the personal-foul column gets.
     *
     * <p>This is the assertion that catches the sim → entity write being dropped: the
     * field is nullable and every other layer would still compile and pass without it.
     *
     * <p><b>§3.19 REBUILT THIS TEST, and the shape is the durable fix the previous
     * version's own javadoc asked for.</b> It used to simulate ONE pinned seed at an
     * inflated 40 possessions/period and open with {@code assertTrue(technicals > 0)}
     * as a precondition against a vacuous pass. That precondition asserted a <b>~13%
     * random event</b> (the per-check technical probability is ~0.00175, so the fixture
     * expected ~0.14 technicals), and it broke <b>twice</b> on passes that touched
     * neither technicals nor fouls — §3.14b added a draw per foul, §3.17 changed what
     * {@code pickShotType} returns — each time costing a re-baseline of the seed
     * (7 → 9 → 12) that bought nothing but the next break.
     *
     * <p>What replaces it: <b>assert the reconciliation identity over a BATCH of seeds
     * and delete the precondition.</b> The identity {@code technicalEvents ==
     * boxTechnicals} holds for <b>every</b> seed — including zero-technical ones, where
     * it reads 0 == 0 and still proves the persisted column is not being written with
     * garbage. So the batch is non-vacuous <b>by construction</b> and there is nothing
     * left to re-pin: no future pass can break it by shifting the RNG stream, only by
     * actually breaking the write. Ten seeds also all but guarantee some technicals
     * appear somewhere in the batch, but nothing depends on that.
     *
     * <p>The fixture is also back to the realistic <b>{@code 25} possessions per
     * period</b> — the baseline {@code sim.default-possessions-per-period}, and what
     * every other test in this class uses. The 40 existed only to make the coin flip a
     * better bet; ⚠ it is possessions per PERIOD, not per game, so 40 was a ~60%
     * inflation of game length, pushing the fixture away from a real game to prop up an
     * assertion that has now been deleted.
     *
     * <p>⚠ <b>Rejected, do not revisit:</b> raising the possession count further (same
     * coin flip, worse fixture) and re-pinning the seed (failed three times).
     */
    @Test
    void technicalFoulsArePersistedOnTheBoxScoreAndReconcileWithTheEvents() {
        // Ten seeds; the identity holds on each one independently, so a failure names
        // the seed it failed on rather than reporting an aggregate that could hide a
        // compensating pair.
        for (long seed : new long[]{1L, 2L, 3L, 5L, 7L, 12L, 42L, 99L, 123L, 777L}) {
            SimResult result = simulator.simulate("CHI", "NY", seed, 25);
            List<GameEventEntity> events = gameEventRepo
                    .findByGameIdOrderBySequenceAsc(result.getGameId());
            List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

            long technicalEvents = events.stream()
                    .filter(e -> e.getPlayType() == PlayType.FOUL)
                    .filter(e -> GameData.TECHNICAL_FOUL_OUTCOME.equals(e.getOutcome()))
                    .count();

            int boxTechnicals = boxScores.stream()
                    .mapToInt(b -> b.getTechnicalFouls() == null ? 0 : b.getTechnicalFouls())
                    .sum();
            assertEquals(technicalEvents, boxTechnicals,
                    "Persisted technicalFouls must reconcile with TECHNICAL_FOUL events"
                            + " (seed " + seed + ")");

            // …and the two counters stay independent on the persisted row, which is the
            // whole point of #032 E: a technical must never have inflated `fouls`.
            long personalFoulEvents = events.stream()
                    .filter(e -> e.getPlayType() == PlayType.FOUL)
                    .filter(e -> e.getPrimaryPlayerId() != null)
                    .filter(e -> !GameData.TECHNICAL_FOUL_OUTCOME.equals(e.getOutcome()))
                    .count();
            int boxFouls = boxScores.stream()
                    .mapToInt(b -> b.getFouls() == null ? 0 : b.getFouls()).sum();
            assertEquals(personalFoulEvents, boxFouls, "seed " + seed);
        }
    }


    // --- §3.18 the counterparty column (decisions.md #041) ---

    /**
     * §3.18 (#041 A/G): <b>the structural invariant that makes a generic
     * {@code opponent_player_id} safe — wherever it is non-null, the opponent is on
     * the OPPOSITE team from {@code primaryPlayerId}, and both are among the two
     * teams on the row.</b>
     *
     * <p>This is the control #041 E chose <i>instead of</i> a stored OFFENSE/DEFENSE
     * side flag. A flag would be written by the same emit site, from the same locals,
     * in the same call as {@code primaryPlayerId} — so the two would fail together and
     * agree wrongly. This assertion's expectation comes from the spec, not the emit
     * site, and it covers <b>every present and future site</b>: a later phase that
     * populates the column with a TEAMMATE fails the build here. That is what keeps
     * the contract "resolve the opponent's team as whichever of offense/defense
     * primary is not on" true without decoding {@code outcome}.
     */
    @Test
    void opponentPlayerIsAlwaysOnTheOppositeTeamFromPrimary() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        Map<String, String> teamByPlayer = teamByPlayer("BOS", "LA");

        long checked = 0;
        for (GameEventEntity e : events) {
            if (e.getOpponentPlayerId() == null) {
                continue;
            }
            String primaryTeam = teamByPlayer.get(e.getPrimaryPlayerId());
            String opponentTeam = teamByPlayer.get(e.getOpponentPlayerId());

            assertNotNull(primaryTeam,
                    "a counterparty event must carry a primary player: " + e.getOutcome());
            assertNotNull(opponentTeam,
                    "the opponent must be a known player: " + e.getOutcome());
            assertNotEquals(primaryTeam, opponentTeam,
                    "opponentPlayerId must be on the OPPOSITE team from primaryPlayerId "
                            + "(#041 A) — a teammate belongs on assistPlayerId (#041 D). "
                            + "Offending event: " + e.getPlayType() + "/" + e.getOutcome());
            assertTrue(
                    primaryTeam.equals(e.getOffenseTeamId())
                            || primaryTeam.equals(e.getDefenseTeamId()),
                    "primary must be on one of the two teams on the row");
            assertTrue(
                    opponentTeam.equals(e.getOffenseTeamId())
                            || opponentTeam.equals(e.getDefenseTeamId()),
                    "opponent must be on one of the two teams on the row");
            checked++;
        }

        assertTrue(checked > 0,
                "§3.18: the counterparty column must actually be populated — "
                        + "a vacuous pass would hide the whole phase");
    }

    /**
     * §3.18 (#041 G — the actual parity win): <b>the PER-CREDITOR steal
     * reconciliation.</b>
     *
     * <p>The pre-§3.18 check was a TOTAL — {@code count(STOLEN events) ==
     * sum(box_score.steals)} — which passes even when the engine credits the
     * <b>wrong player</b>, because the sums still match. With the stealer on the event
     * the identity holds per player X, which is only expressible now.
     */
    @Test
    void stealsReconcilePerCreditorWithTheStolenEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        Map<String, Integer> stealsByEvent = new HashMap<>();
        for (GameEventEntity e : events) {
            if (e.getPlayType() == PlayType.TURNOVER
                    && TurnoverCause.STOLEN.outcome().equals(e.getOutcome())) {
                assertNotNull(e.getOpponentPlayerId(),
                        "every STOLEN turnover must name its stealer (#041 A/B)");
                stealsByEvent.merge(e.getOpponentPlayerId(), 1, Integer::sum);
            } else if (e.getPlayType() == PlayType.TURNOVER) {
                // The other eight causes have ONE actor and no counterparty (#041 C).
                assertNull(e.getOpponentPlayerId(),
                        "only STOLEN carries a counterparty among the turnover causes: "
                                + e.getOutcome());
            }
        }

        assertFalse(stealsByEvent.isEmpty(),
                "§3.18: a 25-possession game must produce at least one steal");

        for (BoxScoreEntity b : boxScores) {
            int expected = b.getSteals() == null ? 0 : b.getSteals();
            int actual = stealsByEvent.getOrDefault(b.getPlayerId(), 0);
            assertEquals(expected, actual,
                    "box_score.steals must reconcile PER CREDITOR with STOLEN events "
                            + "for " + b.getPlayerId() + " (#041 G)");
        }
        // …and no event credits a player with no box-score row.
        int boxTotal = boxScores.stream()
                .mapToInt(b -> b.getSteals() == null ? 0 : b.getSteals()).sum();
        assertEquals(boxTotal, stealsByEvent.values().stream().mapToInt(Integer::intValue).sum(),
                "no STOLEN event may credit a player outside the box score");
    }

    /**
     * §3.18 (#041 G): the same per-creditor shape for BLOCKS, expressible for the
     * first time. #025 F4 only ever got the count-based version, because #025 F2 left
     * the blocker off the event by design — "mirroring the stealer", which copied the
     * gap rather than closing it. Both close here.
     */
    @Test
    void blocksReconcilePerCreditorWithTheBlockedShotEvents() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> boxScores = boxScoreRepo.findByGameId(result.getGameId());

        Map<String, Integer> blocksByEvent = new HashMap<>();
        for (GameEventEntity e : events) {
            if (e.getPlayType() == PlayType.SHOT && e.getOutcome().startsWith("BLOCKED")) {
                assertNotNull(e.getOpponentPlayerId(),
                        "every BLOCKED_* shot must name its blocker (#041 A)");
                blocksByEvent.merge(e.getOpponentPlayerId(), 1, Integer::sum);
            }
        }

        assertFalse(blocksByEvent.isEmpty(),
                "§3.18: a 25-possession game must produce at least one block");

        for (BoxScoreEntity b : boxScores) {
            int expected = b.getBlocks() == null ? 0 : b.getBlocks();
            int actual = blocksByEvent.getOrDefault(b.getPlayerId(), 0);
            assertEquals(expected, actual,
                    "box_score.blocks must reconcile PER CREDITOR with BLOCKED_* events "
                            + "for " + b.getPlayerId() + " (#041 G)");
        }
    }

    /**
     * <b>On every {@code FOUL} event, {@code primaryPlayerId} is the COMMITTER</b> —
     * the player charged {@code recordFoul()}, counted toward the six-foul limit, and
     * whose team is {@code committingTeamId}.
     *
     * <p>This holds at all seven foul sites and is a STRONGER rule than the general
     * counterparty invariant: on {@code SHOT}/{@code BLOCKED_*} and {@code
     * TURNOVER}/{@code STOLEN}, primary is the VICTIM and the actor is the opponent —
     * on a {@code FOUL} the relationship inverts. Nothing enforced it until now; it
     * was true across seven sites by inspection only, which is precisely the shape of
     * the steal/block gap (locally-correct calls, no test, drift three sub-phases
     * later).
     *
     * <p>Asserted structurally: the committer must be on {@code committingTeamId}. A
     * site that ever put the fouled player in primary would flip that and fail here.
     */
    @Test
    void everyFoulEventCarriesTheCommitterAsPrimaryOnTheCommittingTeam() {
        SimResult result = simulator.simulate("CHI", "NY", 12L, 40);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        Map<String, String> teamByPlayer = teamByPlayer("CHI", "NY");

        long fouls = 0;
        for (GameEventEntity e : events) {
            if (e.getPlayType() != PlayType.FOUL) {
                continue;
            }
            assertNotNull(e.getPrimaryPlayerId(), "every FOUL names a committer");
            assertNotNull(e.getCommittingTeamId(),
                    "every FOUL carries committingTeamId: " + e.getOutcome());
            assertEquals(e.getCommittingTeamId(), teamByPlayer.get(e.getPrimaryPlayerId()),
                    "a FOUL's primaryPlayerId must be the COMMITTER, i.e. on "
                            + "committingTeamId — not the fouled player. Offending "
                            + "outcome: " + e.getOutcome());
            fouls++;
        }
        assertTrue(fouls > 0, "a 40-possession game must produce fouls");
    }

    /**
     * The counterparty contract, stated per outcome over a whole game: exactly which
     * events carry an opponent and which are <b>null by contract</b>.
     *
     * <p>The nulls are the point. Three different reasons produce one, and a later
     * pass must not "fix" any of them by populating a reachable player:
     * <ul>
     *   <li><b>No victim is identified</b> — {@code REBOUNDING_FOUL_*} is committed
     *       against the TEAM contesting the board; the FT shooter is a weighted draw
     *       standing in for the award, not the player who was pushed.</li>
     *   <li><b>No counterparty exists</b> — {@code TECHNICAL_FOUL} (behavioral, no
     *       contest), {@code REBOUND}, {@code FREE_THROW}, the unforced turnovers.</li>
     *   <li><b>One exists but is not modelled</b> — {@code OFFENSIVE_FOUL}: the
     *       charge-drawer would need a new RNG draw.</li>
     * </ul>
     */
    @Test
    void theCounterpartyIsPopulatedExactlyWhereAnIndividualVictimIsIdentified() {
        SimResult result = simulator.simulate("CHI", "NY", 12L, 40);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());

        Map<String, Integer> withOpponent = new HashMap<>();
        Map<String, Integer> withoutOpponent = new HashMap<>();
        for (GameEventEntity e : events) {
            String key = e.getPlayType() + "/" + e.getOutcome();
            (e.getOpponentPlayerId() == null ? withoutOpponent : withOpponent)
                    .merge(key, 1, Integer::sum);
        }

        // Populated wherever an individual victim was identified by a real contest.
        for (String key : withOpponent.keySet()) {
            assertTrue(
                    key.equals("TURNOVER/STOLEN")
                            || key.equals("FOUL/SHOOTING_FOUL")
                            || key.equals("FOUL/AND_ONE")
                            || key.equals("FOUL/NON_SHOOTING_FOUL")
                            || key.startsWith("FOUL/FLAGRANT_FOUL_")
                            || key.startsWith("SHOT/BLOCKED_")
                            || key.startsWith("JUMP_BALL/"),
                    "unexpected event carries a counterparty: " + key
                            + " — populating a site because a player is REACHABLE is "
                            + "the trap; it must be one the contest identified");
        }

        // Null by contract, for the three distinct reasons above.
        for (String key : List.of("FOUL/TECHNICAL_FOUL", "FOUL/REBOUNDING_FOUL_DEFENSE",
                "FOUL/OFFENSIVE_FOUL", "TURNOVER/OFFENSIVE_FOUL", "REBOUND/DEFENSIVE")) {
            assertEquals(0, withOpponent.getOrDefault(key, 0),
                    key + " is null BY CONTRACT — see the emit site's comment for why");
        }
        for (String key : withoutOpponent.keySet()) {
            assertFalse(key.startsWith("FREE_THROW/") && withOpponent.containsKey(key),
                    "a FREE_THROW never carries a counterparty: " + key);
        }

        // Precondition: the assertions above must not pass vacuously.
        assertTrue(withOpponent.containsKey("TURNOVER/STOLEN"));
        assertTrue(withOpponent.containsKey("FOUL/SHOOTING_FOUL"));
        assertTrue(withOpponent.containsKey("FOUL/AND_ONE"),
                "a 40-possession game must produce an and-1");
        assertTrue(withOpponent.containsKey("JUMP_BALL/OPENING_TIP"),
                "the losing jumper is the tip's counterparty");
    }

    /**
     * §3.18 (#041 A/C): the third day-one consumer, plus the DELIBERATE nulls.
     * A {@code SHOOTING_FOUL}'s {@code primaryPlayerId} is the defender who committed
     * it, so the counterparty is the fouled shooter. {@code OFFENSIVE_FOUL} (the
     * charge) stays null on BOTH of its events — the drawer is not modelled and
     * picking one needs a new RNG draw (#041 follow-up) — and so does the technical,
     * whose free-throw shooter is not a counterparty.
     */
    @Test
    void shootingFoulsCarryTheFouledShooterAndTheOtherFoulsStayNull() {
        SimResult result = simulator.simulate("CHI", "NY", 12L, 40);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        Map<String, String> teamByPlayer = teamByPlayer("CHI", "NY");

        long shootingFouls = 0;
        for (GameEventEntity e : events) {
            if (e.getPlayType() != PlayType.FOUL) {
                continue;
            }
            if ("SHOOTING_FOUL".equals(e.getOutcome())) {
                assertNotNull(e.getOpponentPlayerId(),
                        "a SHOOTING_FOUL must name the fouled shooter (#041 A)");
                // The committer's team is the defense; the fouled shooter is on offense.
                assertEquals(e.getDefenseTeamId(),
                        teamByPlayer.get(e.getPrimaryPlayerId()),
                        "a shooting foul's primary is the DEFENDER who committed it");
                assertEquals(e.getOffenseTeamId(),
                        teamByPlayer.get(e.getOpponentPlayerId()),
                        "the fouled shooter is on offense");
                shootingFouls++;
            } else if ("AND_ONE".equals(e.getOutcome())
                    || PossessionEngine.NON_SHOOTING_FOUL_OUTCOME.equals(e.getOutcome())) {
                // Also individual-victim fouls: the fouled shooter is identified.
                assertNotNull(e.getOpponentPlayerId(),
                        e.getOutcome() + " names the player who was fouled");
            } else if (e.getOutcome().startsWith("FLAGRANT_FOUL_")) {
                // §3.20 (#042): a flagrant is emitted at THREE sites and the victim
                // column is NOT uniform across them, so it cannot be asserted as one
                // bucket. At the two SHOT sites the fouled shooter is in scope and is
                // named; at the REBOUNDING site awardFlagrant is passed a null
                // fouledPlayerId BY CONTRACT — a loose-ball foul is committed against
                // the team contesting the board and the engine never identifies an
                // individual victim, so the foulDrawing-weighted pickFreeThrowShooter
                // draw is a stand-in for the AWARD, not the person who was hit.
                // Populating it would fabricate a participant (the #041 D trap).
                //
                // ⚠ THIS ASSERTION USED TO READ assertNotNull AND PASSED ONLY BY LUCK.
                // A flagrant is rare (~0.14 / team-game) and rarer still at the
                // rebounding site, so the seeded game simply never produced one until
                // §3.20's tuning shifted RNG consumption. The engine never changed.
                // Assert the COMMITTER instead — that IS uniform, and it is the fact
                // this row is for (line ~695 asserts it for every FOUL; kept here as
                // the flagrant-specific statement of the same contract).
                assertNotNull(e.getPrimaryPlayerId(),
                        e.getOutcome() + " always names the COMMITTER");
                assertEquals(e.getCommittingTeamId(),
                        teamByPlayer.get(e.getPrimaryPlayerId()),
                        "a flagrant's primary is the committer, on committing_team_id");
            } else {
                assertNull(e.getOpponentPlayerId(),
                        "the remaining fouls are null BY CONTRACT: a rebounding foul "
                                + "identifies no individual victim, OFFENSIVE_FOUL's "
                                + "drawer is not modelled, and a technical has no "
                                + "counterparty at all. Saw: " + e.getOutcome());
            }
        }
        assertTrue(shootingFouls > 0,
                "a 40-possession game must produce at least one shooting foul");
    }

    /**
     * §3.18 (#041 C): everything the phase did NOT touch stays null. REBOUND and
     * FREE_THROW events have no counterparty, and a made SHOT carries its assister on
     * {@code assistPlayerId} — the TEAMMATE column — never on the opponent column
     * (#041 D, the migration that was pursued and reversed).
     */
    @Test
    void nonCounterpartyEventsCarryNoOpponentAndAssistsStayOnTheirOwnColumn() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());

        for (GameEventEntity e : events) {
            if (e.getPlayType() == PlayType.REBOUND || e.getPlayType() == PlayType.FREE_THROW) {
                assertNull(e.getOpponentPlayerId(),
                        e.getPlayType() + " has no counterparty (#041 C)");
            }
            if (e.getPlayType() == PlayType.SHOT && !e.getOutcome().startsWith("BLOCKED")) {
                assertNull(e.getOpponentPlayerId(),
                        "only a BLOCKED_* shot carries a counterparty");
            }
            if (e.getAssistPlayerId() != null) {
                assertNull(e.getOpponentPlayerId(),
                        "an assisted make carries a TEAMMATE on assistPlayerId and no "
                                + "opponent — the two columns are different kinds of "
                                + "fact and were deliberately not merged (#041 D)");
            }
        }
    }

    /**
     * §3.20: <b>the three point totals agree — event log, box score, final score.</b>
     * §3.19's identity, asserted here as a TEST rather than only reported by the
     * harness, because the bug it catches is a box-score row going missing and
     * nothing in the suite asserted box-score completeness.
     *
     * <p>⚠ <b>This is the AGGREGATE guard and it is seed-dependent, so it is NOT the
     * real regression test</b> — the underlying defect is ~1 game in 1200 and cannot
     * be pinned by a seed here (the harness runs seeded league rosters; this class is
     * {@code @Transactional} with different players, so the same seed is a different
     * game). {@code RotationStateTest} owns the deterministic guard on the mechanism.
     */
    @Test
    void pointsReconcileAcrossEventLogBoxScoreAndFinalScore() {
        SimResult result = simulator.simulate("POR", "PHO", 4014L, 25);
        List<GameEventEntity> events = gameEventRepo
                .findByGameIdOrderBySequenceAsc(result.getGameId());
        List<BoxScoreEntity> box = boxScoreRepo.findByGameId(result.getGameId());

        Map<String, Integer> eventPointsByPlayer = new HashMap<>();
        for (GameEventEntity e : events) {
            String outcome = e.getOutcome();
            if (outcome == null || !outcome.startsWith("MADE")) {
                continue;
            }
            int value = e.getPlayType() == PlayType.SHOT
                    ? (outcome.contains("3PT") ? 3 : 2)
                    : (e.getPlayType() == PlayType.FREE_THROW ? 1 : 0);
            if (value > 0) {
                eventPointsByPlayer.merge(e.getPrimaryPlayerId(), value, Integer::sum);
            }
        }
        Map<String, Integer> boxPointsByPlayer = new HashMap<>();
        for (BoxScoreEntity b : box) {
            boxPointsByPlayer.put(b.getPlayerId(), b.getPoints() == null ? 0 : b.getPoints());
        }
        for (Map.Entry<String, Integer> e : eventPointsByPlayer.entrySet()) {
            assertTrue(boxPointsByPlayer.containsKey(e.getKey()),
                    "a player who SCORED has no box-score row: " + e.getKey()
                            + " scored " + e.getValue() + " in the event log");
            assertEquals(e.getValue(), boxPointsByPlayer.get(e.getKey()),
                    "box-score points disagree with the event log for " + e.getKey());
        }
        int eventTotal = eventPointsByPlayer.values().stream().mapToInt(Integer::intValue).sum();
        int boxTotal = boxPointsByPlayer.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(eventTotal, boxTotal, "event log vs box score");
        assertEquals(boxTotal, result.getHomeScore() + result.getAwayScore(),
                "box score vs final score");
    }

    // --- Phase 4 (#045 D, E, F, G) ---

    @Test
    void everyRowCarriesTheTeamThePlayerPlayedFor() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        Map<String, String> teams = teamByPlayer("BOS", "LA");
        List<BoxScoreEntity> rows = boxScoreRepo.findByGameId(result.getGameId());
        assertFalse(rows.isEmpty());
        for (BoxScoreEntity row : rows) {
            assertEquals(teams.get(row.getPlayerId()), row.getTeamId(), row.getPlayerId());
        }
    }

    @Test
    void exactlyFivePlayersStartForEachTeam() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<BoxScoreEntity> rows = boxScoreRepo.findByGameId(result.getGameId());
        for (String team : List.of("BOS", "LA")) {
            long starters = rows.stream()
                    .filter(r -> team.equals(r.getTeamId()) && Boolean.TRUE.equals(r.getStarted()))
                    .count();
            assertEquals(5, starters, team);
        }
        assertTrue(rows.stream().allMatch(r -> r.getStarted() != null));
    }

    @Test
    void aTeamMissingAStarterStartsItsFirstBenchPlayer() {
        List<PlayerTeamEntity> roster = playerTeamRepo.findByTeamId("BOS");
        PlayerTeamEntity released = roster.stream()
                .filter(pt -> pt.getLineupRole() == LineupRole.STARTER)
                .findFirst().orElseThrow();
        PlayerTeamEntity firstBench = roster.stream()
                .filter(pt -> pt.getLineupRole() != LineupRole.STARTER && pt.getRotationOrder() != null)
                .min(java.util.Comparator.comparingInt(PlayerTeamEntity::getRotationOrder))
                .orElseThrow();
        playerTeamRepo.delete(released);

        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        List<BoxScoreEntity> bos = boxScoreRepo.findByGameId(result.getGameId()).stream()
                .filter(r -> "BOS".equals(r.getTeamId())).toList();
        assertEquals(5, bos.stream().filter(r -> Boolean.TRUE.equals(r.getStarted())).count());
        assertTrue(bos.stream().anyMatch(r -> r.getPlayerId().equals(firstBench.getPlayerId())
                && Boolean.TRUE.equals(r.getStarted())));
        assertTrue(bos.stream().noneMatch(r -> r.getPlayerId().equals(released.getPlayerId())));
    }

    @Test
    void possessionsAndPlayedAtArePersisted() {
        SimResult result = simulator.simulate("BOS", "LA", 42L, 25);
        GameEntity game = gameRepo.findById(result.getGameId()).orElseThrow();
        assertNotNull(game.getHomePossessions());
        assertTrue(game.getHomePossessions() >= 25 * SimConfig.PERIODS / 2);
        assertEquals(game.getHomePossessions(), game.getAwayPossessions());
        assertEquals(PINNED, game.getPlayedAt());
    }

    // --- §3.24 check-in/check-out events (#050): invariants, not seeded numbers ---

    @Test
    void replayingTheCheckEventsKeepsFiveOnTheFloorAndEveryActorOnIt() {
        Set<String> causes = new HashSet<>();
        for (long seed = 1; seed <= 8; seed++) {
            SimResult result = simulator.simulate("BOS", "LA", seed, 25);
            List<GameEventEntity> events = gameEventRepo
                    .findByGameIdOrderBySequenceAsc(result.getGameId());
            Map<String, String> teamOf = teamByPlayer("BOS", "LA");
            Map<String, Set<String>> floor = Map.of("BOS", new HashSet<>(), "LA", new HashSet<>());
            Map<String, Integer> starters = new HashMap<>(Map.of("BOS", 0, "LA", 0));
            GameEventEntity pendingOut = null;

            for (int i = 0; i < events.size(); i++) {
                GameEventEntity e = events.get(i);
                String id = e.getPrimaryPlayerId();
                if (e.getPlayType() == PlayType.CHECK_IN) {
                    assertEquals(teamOf.get(id), e.getCommittingTeamId(), "a check-in names his team");
                    assertNull(e.getAssistPlayerId());
                    assertNull(e.getOpponentPlayerId());
                    assertTrue(floor.get(e.getCommittingTeamId()).add(id), id + " checks in while on the floor");
                    if (PossessionEngine.STARTER_OUTCOME.equals(e.getOutcome())) {
                        assertEquals(1, e.getPeriod(), "starters check in in period 1");
                        starters.merge(e.getCommittingTeamId(), 1, Integer::sum);
                    } else {
                        assertEquals(PossessionEngine.SUBSTITUTE_OUTCOME, e.getOutcome());
                        assertNotNull(pendingOut, "a substitute checks in only after a check-out");
                        assertEquals(pendingOut.getCommittingTeamId(), e.getCommittingTeamId(),
                                "a check-out is followed by its own team's check-in");
                        pendingOut = null;
                    }
                    continue;
                }
                assertNull(pendingOut, "a check-out is followed immediately by a check-in");
                if (e.getPlayType() == PlayType.CHECK_OUT) {
                    assertEquals(teamOf.get(id), e.getCommittingTeamId(), "a check-out names his team");
                    assertNull(e.getAssistPlayerId());
                    assertNull(e.getOpponentPlayerId());
                    assertTrue(floor.get(e.getCommittingTeamId()).remove(id), id + " checks out while off the floor");
                    causes.add(e.getOutcome());
                    pendingOut = e;
                    continue;
                }
                assertEquals(5, floor.get("BOS").size(), "five on the floor at event " + i);
                assertEquals(5, floor.get("LA").size(), "five on the floor at event " + i);
                if (e.getPlayType() == PlayType.SHOT || e.getPlayType() == PlayType.FREE_THROW
                        || e.getPlayType() == PlayType.TURNOVER || e.getPlayType() == PlayType.FOUL
                        || (e.getPlayType() == PlayType.REBOUND && id != null)) {
                    assertTrue(floor.get(teamOf.get(id)).contains(id),
                            id + " acts on a " + e.getPlayType() + " while off the floor by the log");
                }
                if (e.getAssistPlayerId() != null) {
                    assertTrue(floor.get(teamOf.get(e.getAssistPlayerId())).contains(e.getAssistPlayerId()));
                }
            }
            assertEquals(Map.of("BOS", 5, "LA", 5), starters, "exactly five starters per team");

            for (BoxScoreEntity bs : boxScoreRepo.findByGameId(result.getGameId())) {
                assertEquals(teamOf.get(bs.getPlayerId()), bs.getTeamId());
            }
            long started = boxScoreRepo.findByGameId(result.getGameId()).stream()
                    .filter(BoxScoreEntity::getStarted).count();
            assertEquals(10, started, "ten box-score rows are starts");
        }
        assertTrue(causes.contains(PossessionEngine.FATIGUE_OUTCOME), "precondition: fatigue subs occur");
    }

    @Test
    void theSameSeedLogsTheSameCheckEvents() {
        List<String> first = checkEvents(simulator.simulate("BOS", "LA", 77L, 25));
        List<String> second = checkEvents(simulator.simulate("BOS", "LA", 77L, 25));
        assertFalse(first.isEmpty());
        assertEquals(first, second);
    }

    private List<String> checkEvents(SimResult result) {
        return gameEventRepo.findByGameIdOrderBySequenceAsc(result.getGameId()).stream()
                .filter(e -> e.getPlayType() == PlayType.CHECK_IN || e.getPlayType() == PlayType.CHECK_OUT)
                .map(e -> e.getSequence() + " " + e.getPeriod() + " " + e.getPlayType() + " "
                        + e.getOutcome() + " " + e.getPrimaryPlayerId() + " " + e.getCommittingTeamId())
                .toList();
    }

    /** Player → team, over the two teams on the game. */
    private Map<String, String> teamByPlayer(String homeTeamId, String awayTeamId) {
        Map<String, String> map = new HashMap<>();
        for (String teamId : List.of(homeTeamId, awayTeamId)) {
            playerTeamRepo.findByTeamId(teamId)
                    .forEach(pt -> map.put(pt.getPlayerId(), teamId));
        }
        return map;
    }

    private int pointsFromEntity(GameEventEntity e) {
        if (e.getPlayType() == PlayType.SHOT && e.getOutcome().startsWith("MADE")) {
            return e.getOutcome().contains("3PT") ? 3 : 2;
        }
        // §3.11 (#029 D): FT outcomes are self-describing (MADE_SHOOTING /
        // MADE_BONUS / MADE_AND_ONE), so this is a prefix read, not an exact match.
        if (e.getPlayType() == PlayType.FREE_THROW && e.getOutcome().startsWith("MADE")) {
            return 1;
        }
        return 0;
    }

}
