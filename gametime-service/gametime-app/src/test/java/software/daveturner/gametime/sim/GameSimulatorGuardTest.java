package software.daveturner.gametime.sim;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.daveturner.gametime.entity.PlayType;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSimulatorGuardTest {

    private PlayerGameState h1;
    private PlayerGameState a1;
    private PlayerGameState a2;
    private List<PlayerGameState> home;
    private List<PlayerGameState> away;
    private GameData data;
    private final List<GameData.EventRecord> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        h1 = TestPlayerFactory.create("h1", "H", 10);
        a1 = TestPlayerFactory.create("a1", "A", 10);
        a2 = TestPlayerFactory.create("a2", "A", 10);
        h1.markTookFloor();
        h1.markStartedGame();
        a1.markTookFloor();
        home = List.of(h1);
        away = List.of(a1, a2);
        data = new GameData();
        data.setHomeTeamId("H");
        data.setAwayTeamId("A");

        // h1 starts, a1 comes off the bench, then h1 makes a three; the engine counts it on both sides.
        events.add(checkIn("h1", "H", PossessionEngine.STARTER_OUTCOME));
        events.add(checkIn("a1", "A", PossessionEngine.SUBSTITUTE_OUTCOME));
        events.add(new GameData.EventRecord("H", "A", 1, 1, PlayType.SHOT, "MADE_3PT",
                "h1", null, null, null));
        h1.recordFieldGoalAttempt();
        h1.recordThreePointAttempt();
        h1.recordFieldGoalMade(3);
        h1.recordThreePointMade();
        data.addScore("H", 3);
    }

    private static GameData.EventRecord checkIn(String playerId, String teamId, String outcome) {
        return new GameData.EventRecord("H", "A", 1, 0, PlayType.CHECK_IN, outcome,
                playerId, null, teamId, null);
    }

    private void verify() {
        GameSimulator.verifyAgainstCounters(BoxScoreSummarizer.summarize(events), home, away, data);
    }

    @Test
    void agreeingLogAndCountersPass() {
        assertDoesNotThrow(this::verify);
    }

    @Test
    void aDesyncedCounterThrowsNamingPlayerColumnAndBothValues() {
        h1.recordAssist();
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("h1"), e.getMessage());
        assertTrue(e.getMessage().contains("assists derived 0"), e.getMessage());
        assertTrue(e.getMessage().contains("counted 1"), e.getMessage());
    }

    @Test
    void aDoctoredEventListThrows() {
        events.add(new GameData.EventRecord("A", "H", 1, 2, PlayType.REBOUND, "DEFENSIVE",
                "a1", null, null, null));
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("defensive_rebounds"), e.getMessage());
    }

    @Test
    void anEventCreditingAPlayerWhoNeverTookTheFloorThrows() {
        events.add(new GameData.EventRecord("A", "H", 1, 2, PlayType.REBOUND, "DEFENSIVE",
                "a2", null, null, null));
        a2.recordDefensiveRebound();
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("a2"), e.getMessage());
        assertTrue(e.getMessage().contains("never took the floor"), e.getMessage());
    }

    @Test
    void anEventCreditingAPlayerOutsideBothSquadsThrows() {
        events.add(new GameData.EventRecord("A", "H", 1, 2, PlayType.REBOUND, "DEFENSIVE",
                "x9", null, null, null));
        assertThrows(IllegalStateException.class, this::verify);
    }

    @Test
    void aTeamScoreThatDisagreesWithDerivedPointsThrows() {
        data.addScore("A", 2);
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("away team A points derived 0"), e.getMessage());
    }

    @Test
    void aHomeScoreThatDisagreesThrows() {
        data.addScore("H", 1);
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("home team H"), e.getMessage());
    }

    @Test
    void aPlayerWhoTookTheFloorWithNoCheckInThrows() {
        a2.markTookFloor();
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("a2 took_floor derived false"), e.getMessage());
        assertTrue(e.getMessage().contains("counted true"), e.getMessage());
    }

    @Test
    void aCheckInForAPlayerWhoNeverTookTheFloorThrows() {
        events.add(checkIn("a2", "A", PossessionEngine.SUBSTITUTE_OUTCOME));
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("a2 took_floor derived true"), e.getMessage());
    }

    @Test
    void aStarterCheckInForABenchPlayerThrows() {
        events.add(checkIn("a1", "A", PossessionEngine.STARTER_OUTCOME));
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("a1 started derived true"), e.getMessage());
        assertTrue(e.getMessage().contains("counted false"), e.getMessage());
    }

    @Test
    void aStarterWithNoStarterCheckInThrows() {
        a1.markStartedGame();
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("a1 started derived false"), e.getMessage());
    }

    @Test
    void aCheckInForTheWrongTeamThrows() {
        events.set(0, checkIn("h1", "A", PossessionEngine.STARTER_OUTCOME));
        IllegalStateException e = assertThrows(IllegalStateException.class, this::verify);
        assertTrue(e.getMessage().contains("h1 team_id derived A"), e.getMessage());
        assertTrue(e.getMessage().contains("counted H"), e.getMessage());
    }
}
