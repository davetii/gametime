package software.daveturner.gametime.sim;

import software.daveturner.gametime.model.PlayerSkills;
import software.daveturner.gametime.model.RosterEntry;
import software.daveturner.gametime.model.Team;
import software.daveturner.gametime.service.TeamQueryService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * The harness's parity pass (#055 F): an engine-only round robin of the harness teams and a ±2
 * all-skills ladder, report-only. Reading: docs/calibration.md, "Team-strength spread".
 */
final class ParityPass {

    static final int LADDER_PAIRS = 300;
    static final double LADDER_DELTA = 2.0;
    static final int STAR_MIN_GAMES = 15;
    static final double TS_MIN_FGA_PER_GAME = 8.0;
    static final int FG_SPREAD_MIN_FGA = 300;

    record Shift(Function<PlayerSkills, BigDecimal> get, BiConsumer<PlayerSkills, BigDecimal> set) { }

    // Every skill a contest reads; foulProne and the unread skills stay.
    static final List<Shift> SHIFTED = List.of(
            new Shift(PlayerSkills::getAcumen, PlayerSkills::setAcumen),
            new Shift(PlayerSkills::getBallSecurity, PlayerSkills::setBallSecurity),
            new Shift(PlayerSkills::getPassing, PlayerSkills::setPassing),
            new Shift(PlayerSkills::getTeamOffense, PlayerSkills::setTeamOffense),
            new Shift(PlayerSkills::getDrive, PlayerSkills::setDrive),
            new Shift(PlayerSkills::getFreeThrows, PlayerSkills::setFreeThrows),
            new Shift(PlayerSkills::getLongRange, PlayerSkills::setLongRange),
            new Shift(PlayerSkills::getPerimeter, PlayerSkills::setPerimeter),
            new Shift(PlayerSkills::getPost, PlayerSkills::setPost),
            new Shift(PlayerSkills::getOffenseRebound, PlayerSkills::setOffenseRebound),
            new Shift(PlayerSkills::getFinishing, PlayerSkills::setFinishing),
            new Shift(PlayerSkills::getFoulDrawing, PlayerSkills::setFoulDrawing),
            new Shift(PlayerSkills::getIndividualDefense, PlayerSkills::setIndividualDefense),
            new Shift(PlayerSkills::getTeamDefense, PlayerSkills::setTeamDefense),
            new Shift(PlayerSkills::getDefenseRebound, PlayerSkills::setDefenseRebound),
            new Shift(PlayerSkills::getRimProtection, PlayerSkills::setRimProtection),
            new Shift(PlayerSkills::getStealing, PlayerSkills::setStealing),
            new Shift(PlayerSkills::getShotContest, PlayerSkills::setShotContest));

    private final String[] teams;
    private final SimConfig config;
    private final GameSimulator simulator;
    private final PossessionEngine engine;
    private final TeamQueryService teamQueryService;

    ParityPass(String[] teams, SimConfig config, GameSimulator simulator, PossessionEngine engine,
               TeamQueryService teamQueryService) {
        this.teams = teams;
        this.config = config;
        this.simulator = simulator;
        this.engine = engine;
        this.teamQueryService = teamQueryService;
    }

    private record Game(GameData data, List<PlayerGameState> home, List<PlayerGameState> away) {
        int margin() { return data.getHomeScore() - data.getAwayScore(); }
    }

    // As GameSimulator.simulate builds a game, minus the event log and the DB.
    private Game play(Team h, Team a, long seed) {
        List<PlayerGameState> hs = simulator.buildRotation(h);
        List<PlayerGameState> as = simulator.buildRotation(a);
        CoachModifiers hm = CoachModifiers.from(h.getCoach(), config);
        CoachModifiers am = CoachModifiers.from(a.getCoach(), config);
        TeamContext home = new TeamContext(h.getId().getValue(), new RotationState(hs, hm, config), hm);
        TeamContext away = new TeamContext(a.getId().getValue(), new RotationState(as, am, config), am);
        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
        GameData data = engine.simulate(home, away, config.defaultPossessionsPerPeriod(), rng);
        return new Game(data, hs, as);
    }

    private Team team(String id, double delta) {
        Team t = teamQueryService.getTeam(id).orElseThrow();
        if (delta != 0) {
            for (RosterEntry e : t.getPlayers()) {
                shift(e.getPlayer().getSkills(), delta);
            }
        }
        return t;
    }

    static void shift(PlayerSkills skills, double delta) {
        for (Shift s : SHIFTED) {
            BigDecimal v = s.get().apply(skills);
            if (v != null) {
                s.set().accept(skills, v.add(BigDecimal.valueOf(delta)));
            }
        }
    }

    void print(long seed) {
        System.out.println();
        System.out.println("======== PARITY (#055 F — engine-only round robin, report-only) ========");
        roundRobin(seed);
        ladder(seed);
        System.out.println("========================================================================");
    }

    private void roundRobin(long seed) {
        int n = teams.length;
        List<List<Integer>> margins = new ArrayList<>();
        for (int i = 0; i < n; i++) margins.add(new ArrayList<>());
        // Per team: FGA, FGM, FTA, then the opponent's FGA, FGM, FTA.
        double[][] factors = new double[n][6];
        // Per player: games on the floor, points, FGA, FGM, FTA.
        Map<String, long[]> players = new HashMap<>();
        List<Integer> finals = new ArrayList<>();
        LateMargins late = LateMargins.NONE;
        long s = seed;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int hi = (i + j) % 2 == 0 ? i : j;
                int ai = hi == i ? j : i;
                Game g = play(team(teams[hi], 0), team(teams[ai], 0), s++);
                int m = g.margin();
                finals.add(m);
                margins.get(hi).add(m);
                margins.get(ai).add(-m);
                late = late.plus(g.data().getLateMargins());
                addFactors(factors[hi], g.home(), g.away());
                addFactors(factors[ai], g.away(), g.home());
                for (List<PlayerGameState> squad : List.of(g.home(), g.away())) {
                    for (PlayerGameState p : squad) {
                        long[] t = players.computeIfAbsent(p.getPlayerId(), k -> new long[5]);
                        t[0] += p.getOnFloorPossessions() > 0 ? 1 : 0;
                        t[1] += p.getPoints();
                        t[2] += p.getFieldGoalsAttempted();
                        t[3] += p.getFieldGoalsMade();
                        t[4] += p.getFreeThrowsAttempted();
                    }
                }
            }
        }
        printTeamSpread(margins);
        printFactors(factors, n - 1);
        printMargins(finals, late);
        printStars(players.values());
    }

    private static void addFactors(double[] t, List<PlayerGameState> own, List<PlayerGameState> opp) {
        for (PlayerGameState p : own) {
            t[0] += p.getFieldGoalsAttempted();
            t[1] += p.getFieldGoalsMade();
            t[2] += p.getFreeThrowsAttempted();
        }
        for (PlayerGameState p : opp) {
            t[3] += p.getFieldGoalsAttempted();
            t[4] += p.getFieldGoalsMade();
            t[5] += p.getFreeThrowsAttempted();
        }
    }

    private void printTeamSpread(List<List<Integer>> margins) {
        int n = margins.size();
        double[] rating = new double[n];
        double within = 0;
        for (int i = 0; i < n; i++) {
            double[] v = margins.get(i).stream().mapToDouble(Integer::doubleValue).toArray();
            rating[i] = mean(v);
            within += variance(v);
        }
        within /= n;
        double raw = variance(rating);
        double trueSd = Math.sqrt(Math.max(0, raw - within / (n - 1)));
        System.out.printf("Team-strength spread (true sd, pts/g): %.2f   (target ~5.87 — SOURCED, ESPN 2025-26)%n",
                trueSd);
        System.out.printf("  raw sd %.2f · within-team game sd %.2f · best %+.1f · worst %+.1f   (real raw 6.11)%n",
                Math.sqrt(raw), Math.sqrt(within),
                Arrays.stream(rating).max().orElse(0), Arrays.stream(rating).min().orElse(0));
    }

    private static void printFactors(double[][] factors, int gamesPerTeam) {
        int n = factors.length;
        double[] fg = new double[n];
        double[] fga = new double[n];
        double[] ftr = new double[n];
        for (int i = 0; i < n; i++) {
            double[] t = factors[i];
            fg[i] = 100 * t[1] / t[0] - 100 * t[4] / t[3];
            fga[i] = (t[0] - t[3]) / gamesPerTeam;
            ftr[i] = 100 * t[2] / t[0] - 100 * t[5] / t[3];
        }
        System.out.printf("Factor spreads (sd over teams): FG%% diff %.2f pp · FGA diff %.2f /g · FTr diff %.2f"
                + "   (ballpark ~2.37 · 2.41 · 3.24 — SOURCED)%n", sd(fg), sd(fga), sd(ftr));
    }

    private static void printMargins(List<Integer> finals, LateMargins late) {
        double games = finals.size();
        double[] abs = finals.stream().mapToDouble(m -> Math.abs(m)).toArray();
        System.out.printf("Final margins: mean |m| %.2f · <=5 %.1f%% · >=20 %.1f%%"
                        + "   (ballpark ~13.3 · 24.5%% · 22.8%% — SOURCED)%n",
                mean(abs), 100 * Arrays.stream(abs).filter(x -> x <= 5).count() / games,
                100 * Arrays.stream(abs).filter(x -> x >= 20).count() / games);
        System.out.printf("Late steps within 5 / 10: %.1f%% / %.1f%% of %d closing-window steps"
                        + "   (ballpark ~31.5%% / 50.7%% — SOURCED)%n",
                100.0 * late.withinFive() / late.steps(), 100.0 * late.withinTen() / late.steps(), late.steps());
    }

    private void printStars(java.util.Collection<long[]> players) {
        List<double[]> stars = new ArrayList<>();
        List<Double> fgByPlayer = new ArrayList<>();
        for (long[] t : players) {
            if (t[2] >= FG_SPREAD_MIN_FGA) fgByPlayer.add(100.0 * t[3] / t[2]);
            if (t[0] >= STAR_MIN_GAMES) {
                double g = t[0];
                stars.add(new double[]{t[1] / g, (double) t[3] / Math.max(1, t[2]),
                        t[1] / (2.0 * (t[2] + 0.44 * t[4])), t[2] / g});
            }
        }
        stars.sort((x, y) -> Double.compare(y[0], x[0]));
        double perTeam = teams.length;
        double[] ts8 = stars.stream().filter(x -> x[3] >= TS_MIN_FGA_PER_GAME).mapToDouble(x -> x[2]).toArray();
        System.out.printf("Stars (>=%d games): top %.1f ppg · top-10 %.1f · 25+ %.2f/team · 20+ %.2f/team"
                        + "   (real 33.5 · 28.7 · 0.50 · 1.33; observed)%n", STAR_MIN_GAMES,
                stars.get(0)[0], stars.subList(0, 10).stream().mapToDouble(x -> x[0]).average().orElse(0),
                stars.stream().filter(x -> x[0] >= 25).count() / perTeam,
                stars.stream().filter(x -> x[0] >= 20).count() / perTeam);
        System.out.printf("  top-20 scorers FG%% %.1f · TS%% %.1f · TS%% sd (>=8 FGA/g) %.2f"
                        + "   (real 48.6 · 61.0 · 3.58; observed)%n",
                100 * stars.subList(0, 20).stream().mapToDouble(x -> x[1]).average().orElse(0),
                100 * stars.subList(0, 20).stream().mapToDouble(x -> x[2]).average().orElse(0), 100 * sd(ts8));
        System.out.printf("  player FG%% sd (>=%d FGA) %.2f over %d players   (real 6.04; watch-only, gametime-9up)%n",
                FG_SPREAD_MIN_FGA, sd(fgByPlayer.stream().mapToDouble(Double::doubleValue).toArray()),
                fgByPlayer.size());
    }

    private void ladder(long seed) {
        int n = teams.length;
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                pairs.add(new int[]{i, j});
            }
        }
        Collections.shuffle(pairs, new Random(42));
        double down = ladderMargin(pairs, -LADDER_DELTA, seed);
        double up = ladderMargin(pairs, LADDER_DELTA, seed);
        System.out.printf("Ladder (every contested skill of one side ±%.0f, %d pairings): margin %+.2f at -%.0f,"
                        + " %+.2f at +%.0f%n", LADDER_DELTA, LADDER_PAIRS, down, LADDER_DELTA, up, LADDER_DELTA);
        System.out.printf("  slope %.2f pts/g per skill point   (derived ~4.2 from the sourced spread; observed)%n",
                (up - down) / (2 * LADDER_DELTA));
    }

    private double ladderMargin(List<int[]> pairs, double delta, long seed) {
        double sum = 0;
        for (int k = 0; k < LADDER_PAIRS; k++) {
            int[] p = pairs.get(k);
            boolean shiftHome = k % 2 == 0;
            Game g = play(team(teams[p[0]], shiftHome ? delta : 0), team(teams[p[1]], shiftHome ? 0 : delta),
                    seed + k);
            sum += shiftHome ? g.margin() : -g.margin();
        }
        return sum / LADDER_PAIRS;
    }

    static double mean(double[] v) {
        return Arrays.stream(v).average().orElse(0);
    }

    static double variance(double[] v) {
        double m = mean(v);
        return Arrays.stream(v).map(x -> (x - m) * (x - m)).average().orElse(0);
    }

    static double sd(double[] v) {
        return Math.sqrt(variance(v));
    }
}
