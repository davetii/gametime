# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.25 — substitution cadence, EXECUTED (2026-11).** The third sub-phase of
the Phase 3 revisit, [decisions.md](decisions.md) **#051**. **Next session: the next design
pass** (`gametime-a0f`, who comes in, is unblocked). This page is rewritten then.

**The problem, in one line:** the engine gives each player the right total minutes but
builds them from tiny stretches. It subs ~87 times per team-game; real teams sub ~31.

`gametime-a0f` (**which** bench player comes in) waits on this phase (**when** a player
leaves or returns, #051 C), so the two changes are measured separately.

---

## Design pass — how each question resolved

The reasoning behind #051's letters. Deleted when §3.25 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | The target | #051 A | Counted from every 2025-26 game: 31.1 subs per team-game. Subs made at quarter breaks count, because the engine has no breaks. `TARGET`: Dave's call |
| 2 | How to make players stay on longer | #051 B, C | Players tire about 4 min into a stint today, so no return rule alone helps (tried: 87.5 → 81.3). Slower tiring plus "must be rested to come back" gives 7.5-min starter stints with the same total minutes. A minimum-minutes timer was considered (Dave's "standard mode") and is not needed: the slower tiring already does its job, and on today's tiring rate a timer would keep exhausted players on |
| 3 | Foul trouble | #051 D, E, F | Today the bench decision is re-rolled every possession, so a player flickers on and off (29 of the 87 subs). Now it is made once per new foul and he sits until the next period. Dave's "strategy mode" became the closing window: in the last ~5 min and in overtime, benched foul-trouble players may come back |
| 4 | Fixed sub moments vs every possession | #051 G | The engine still checks between every possession. The count comes down because of the rules above, not by limiting when subs may happen |
| 5 | Randomness | #051 H | A compliance check, not a feature: the same seed must replay the same game, so the engine must pull the same number of random numbers every possession. It still does; nothing to build |
| 6 | Foul-outs and ejections | #051 I | They must leave at once. If the new rules would keep every bench player out, the forced sub ignores them rather than leave a disqualified player on |
| 7 | Side effects | #051 K | Measured on a throwaway prototype (table below), since reverted. The 3P% rise is accepted as a known gap: Dave's call |
| 8 | New report lines | #051 J | The sub count alone can be gamed (short starter stints, long bench ones). Minutes per stint shows the shape; on-floor energy shows the change did not also make players fresher or more tired |
| 9 | Does plus/minus (`gametime-qs7`) wait? | #051 L | No: it adds up the score while each player is on, whatever the sub pattern |

### Calls for Dave

1. ~~Is the sub count a `TARGET`?~~ **Resolved (Dave, 2026-11): `TARGET` 31.1**, stint length
   a `ballpark`.
2. ~~Foul trouble in the fourth quarter?~~ **Resolved (Dave, 2026-11): sit until the next
   period, plus the closing window (prototype variant L1).** Accepted cost: foul-outs 0.21 →
   0.27 (real 0.11).
3. ~~3P% lands about +0.5 over its ±0.25 band, with `base-three` frozen?~~ **Resolved (Dave,
   2026-11): accepted as a known gap.** No tuning; `base-three` stays frozen. The cause is who
   is on the floor, not tiredness (on-floor energy fell slightly; each half of the change
   alone raised 3P% 0.4–0.6).

### Prototype measurements (throwaway, reverted)

Means over seeds 1000–5000; `+6–10` rows are seeds 6000–10000; `10 seeds` rows cover both.
Base = `main` at `c3b06db`. "Energy" is the mean energy and fatigue factor of the players
on the floor. "Late" is the sub rate in the closing window against the rest of the game.

| Variant | Subs | FATIGUE | FOUL_TROUBLE | Stint (S / B) | Energy | Late | Foul-outs | 4/5/6 | Slot 1 | Pts | 3P% |
|---|---|---|---|---|---|---|---|---|---|---|---|
| base | 87.5 | 58.3 | 29.0 | 2.60 (2.55 / 2.69) | 79.2 / .942 | | 0.220 | 1.15/.62/.22 | 36.1 | 114.9 | 36.18 |
| base +6–10 | 87.2 | 57.9 | 29.1 | 2.60 | 79.3 | | 0.209 | 1.19/.58/.21 | 36.1 | 115.6 | 36.40 |
| return threshold 90 only | 81.3 | 52.3 | 28.7 | 2.78 | | | 0.193 | | 36.2 | 114.6 | 36.10 |
| foul roll per foul + hold only | 68.9 | 66.3 | 2.3 | 3.26 (3.76 / 2.65) | | | 0.242 | 1.13/.64/.24 | 36.2 | 115.9 | 36.60 |
| slower tiring + threshold 95 only | 51.0 | 27.0 | 23.8 | 4.30 (3.96 / 5.09) | 80.0 / .944 | | 0.193 | | 36.9 | 116.2 | 36.74 |
| B–E, no closing window, 10 seeds | 30.4 | 27.7 | 2.4 | 6.80 (7.57 / 5.72) | 77.9 / .938 | ×0.98 | 0.206 | 1.14/.65/.21 | 37.1 | 115.9 | 36.82 |
| B–E, no hold | 31.3 | 28.3 | 2.6 | 6.62 | 78.7 | | **0.344** | 1.02/.69/.34 | 37.7 | 115.4 | 36.52 |
| B–E, 12-step Q4/OT hold | 30.9 | 28.1 | 2.5 | 6.70 | 78.2 | | **0.277** | 1.05/.66/.28 | 37.2 | 115.8 | 36.72 |
| B–E, starter bonus 4 | 32.0 | 29.4 | 2.3 | 6.51 (7.03 / 5.76) | 78.9 | | 0.203 | | 37.0 | 116.0 | 36.90 |
| B–E, starter bonus 0 | 34.1 | 31.6 | 2.4 | 6.14 (6.46 / 5.66) | 80.1 | | 0.200 | | 36.5 | 115.9 | 36.88 |
| **#051 = B–E + closing window (L1), 10 seeds** | **30.6** | 28.3 | 2.0 | **6.75 (7.49 / 5.70)** | 78.1 / .939 | ×1.06 | **0.268** | 1.06/.67/.27 | 37.3 | 115.7 | 36.73 |
| L1 + no return threshold late (L2), 10 seeds | 31.7 | 29.4 | 2.0 | 6.56 (7.30 / 5.50) | 78.2 | **×1.40** | 0.260 | 1.06/.68/.26 | 37.3 | 115.8 | 36.74 |
| real (2025-26) | **31.1** | | | **6.91 (7.47 / 5.73)** | | **×1.15** | 0.106 | 1.01/.43/.11 | 35.5 | 115.6 | 36.0 |

Read off it: every other line stayed within ±0.4 of base (FG% +0.2, FTA −0.1, fouls −0.1,
TO flat, FG% by period flat). **The top-minutes slot leaves its band** (37.3 vs ~34–36).
Starter bonus 0 pulls it to 36.5 but shortens starter stints to 6.5 (real 7.5) and leaves
3P% where it was.

---

## §3.25 execution plan (decisions.md #051 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 2–4
touch `RotationState` and `PossessionEngine`, so run the sim tests **alone** afterwards
(CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: game outcomes change.** Every seeded game diverges from its first
changed sub. Seeded tests re-baseline and that is expected; an **invariant** test failing
(five on the floor, check-out/check-in pairing, the draw count, never-below-5) is a finding.
Judge by **10-seed** means: 3P% and slot 1 are the rows at stake, and 5 seeds is too coarse
for a 0.25 band. Profile from the ENVIRONMENT; confirm `Profiles: local,baseline` and all
four reconciliation lines `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000 6000 7000 8000 9000 10000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [x] Run the ten seeds **before any change**; keep the output. Expect the *base* rows above
      to the decimal. ⚠ calibration.md's Current column predates #049 (it reads points
      115.82, FTA 23.56; today's 5-seed base is 114.92, 23.80). Compare against this run.

**Step 1 — `SimConfig` (#051 B, D, F)**
- [x] New tunable `sim.sub-reentry-energy-threshold=95.0` (energy points). Private final +
      accessor, **no Java initializer**, value only in `application-baseline.properties`.
- [x] `sim.energy-drain-per-possession` 2.6 → **1.4**, `sim.energy-recovery-per-possession`
      5.5 → **2.96** (the ratio is kept).
- [x] **Remove** `sim.foul-trouble-freshness-margin`: field, binding, accessor, properties
      line. The count stays **64 tunables**: confirm all four places agree (header comment,
      `baseline()`'s javadoc, its error message, `SimConfigProfileBindingTest.EXPECTED_TUNABLE`).
- [x] New static `CLOSING_WINDOW_FRACTION = 0.10`: the window's definition, not a knob.
      **29 → 30 statics**; update CLAUDE.md's "64 tunables / 29 statics" line.
- [x] `foul-trouble-sit-probabilities`' javadoc and properties comment: a probability **per
      new foul**, no longer per possession.
- [x] Regenerate `docs/constants.md`
      (`mvn -f gametime-service/pom.xml -pl gametime-tools compile exec:java`).
      `nineties` sets none of these keys, so it inherits them.

**Step 2 — the rotation knows the period and the closing window (#051 E, F)**
- [x] Before `advancePossession`, `PossessionEngine.simulate()` tells each rotation the
      period and whether this step is in the closing window: the last
      `round(CLOSING_WINDOW_FRACTION × pacedPossessions × 2 × PERIODS)` steps of the last
      regulation period (20 of 200 at default pace), or any overtime period. No RNG.

**Step 3 — slower tiring, rested to return (#051 B, C)**
- [x] `runFatigueSubs`' replacement pool: within `rotationDepth`, eligible, not held (Step 4),
      **energy ≥ `subReentryEnergyThreshold()`**, and still fresher than the tired player.
      No candidate means the tired player stays on, as today.
- [x] Who is picked from that pool is unchanged (freshest, then squad order). That is
      `gametime-a0f`'s to change.

**Step 4 — foul trouble: once per foul, held, released late (#051 D, E, F, I)**
- [x] `PlayerGameState` gains two fields: his foul count at the last bench decision, and the
      period he is held through. They are a record; foul trouble itself stays derived from
      `fouls` (#031 E).
- [x] Candidate: the most foul-troubled on-floor player who is not disqualified, has
      `sit probability > 0` at his foul count and **more fouls than at his last decision**;
      tie-breaks as today. Record the decision **before** reading the roll, so a miss or a
      yield (no eligible replacement) uses it up; he stays on until his next foul.
- [x] On a sit: swap (outcome `FOUL_TROUBLE`), then hold him through the current period.
      A held player is excluded from **both** soft pools (fatigue and foul-trouble
      replacements), **not** from `replaceFouledOut`'s full-bench reach (#051 I).
- [x] **In the closing window**: no hold applies, and a new foul is recorded but never
      benches (the decision is used up, so it is not re-rolled after the window). The
      fatigue rules, the return threshold included, are unchanged in the window.
- [x] Delete the freshness-margin branch.
- [x] ⚠ The three draws stay where they are: `foulTroubleRoll`, `technicalRoll`,
      `committerRoll`, taken first and unconditionally, every possession (#051 H).

**Step 5 — tests**
- [x] Rewrite the cases built on the per-possession sit or the margin (`RotationStateTest`):
      `foulTroubleSubRequiresAFresherReplacement` (~423),
      `aFoulTroubledPlayerIsBenchedMoreOftenThanACleanOneOverARun` (~539),
      `aFoulTroubleBenchedPlayerDoesNotReturnOnTheNextCheckWhileTired` (~634),
      `aFoulTroubledPlayerDoesNotOscillateOnAndOffTheFloor` (~658). Re-check
      `tiredStarterIsEventuallySubbedForFreshBench` (~245) and
      `restedPlayerBecomesEligibleToReturn` (~261) against the slower rates and the threshold.
- [x] New cases: no return below the threshold; one decision per new foul; a held player is
      off until the period changes; the closing window releases a held player and benches
      nobody new; a forced sub may bring on a held or under-rested player;
      `foulTroubleSubTakesExactlyOneUnconditionalDrawPerCall` (~739) still passes; the
      closing-window boundary at default pace (step 180 of 200) and in overtime
      (`PossessionEngineTest`).
- [x] `SimConfigTest`'s drain and threshold cases (~234–263) read the accessors, so they move
      with the values. Confirm.
- [x] Full suite, then the sim tests alone. Re-baseline every seeded assertion that moves and
      list them in the commit message.

**Step 6 — report lines (#051 J)**
- [x] `Stint length (min)`: team minutes ÷ check-ins (`STARTER` included), overall and split
      starters / bench, `(ballpark ~6.9; starters 7.5, bench 5.7 — ESPN pbp 2025-26)`.
      Lineups carry across periods, as the real count does.
- [x] `On-floor energy`: mean `currentEnergy` and `fatigueFactor` per on-floor player per
      possession. The engine has to expose it (builder's call: a `GameData` tally or a
      `RotationState` accessor); the prototype's static counters are not the shape to ship.
- [x] The check-outs line takes `(target ~31.1 — SOURCED, ESPN play-by-play 2025-26)`.

**Step 7 — measure and re-tune (#051 K)**
- [x] Ten seeds after; the bold **#051** row above is the expected landing (±noise).
- [x] **Top-minutes slot** — *accepted as a gap (Dave, 2026-11): neither lever reached the band; `gametime-asb`.* (~37.3 vs ~34–36): first lever `sim.starter-sub-threshold-bonus`
      (measured: 0 → 36.5, but starter stints fall to 6.5); also try
      `sim.base-sub-energy-threshold`. Keep starters' stints longer than bench (real 7.5 > 5.7).
- [x] **3P%**: no tuning (call 3). Record the 10-seed landing; a rise of about +0.5 is the
      accepted gap. A landing far beyond that is a finding: stop and look.
- [x] Points, FTA, fouls: re-land only if out of band (FGA on `base-no-basket-foul`, FTA on
      `non-shooting-foul-share`). Re-measure `PERSONAL_FOULS_PER_TEAM_GAME`.
- [x] Technicals: the per-check rate assumes ~200 checks per team-game, which still holds.
      Confirm the row did not move.
- [x] `mvn install` (the JaCoCo gate).

**Step 8 — docs**
- [x] [calibration.md](calibration.md): a `Substitutions` `TARGET` row (31.1) and a
      `Stint length` `ballpark` row; a source bullet (*Verified facts* below); the Foul-outs
      section's landing (~0.27, the accepted closing-window cost); the 3P% row's Rule notes
      the accepted rise from this phase (it is already a residual-class row); re-measure the Current
      column at 5 seeds 1000–5000 and re-date it.
- [x] [engine-traps.md](engine-traps.md): the threshold alone barely moves the count; any
      earlier foul-trouble return raises foul-outs (0.34 / 0.28 / 0.27 / 0.21); the
      freshness-margin and per-possession sit-curve findings marked superseded by #051 (the
      newer entry wins, and the line says so); 3P%'s measured cause.
- [x] [game.md](game.md) *Foul-trouble sub* (~181–200: "sticky sit, earned return") and the
      fatigue lines (~161–177); [coach.md](coach.md) ~70–75; [player.md](player.md) ~280;
      [possession-flow-model.md](possession-flow-model.md) §3.5. No `#NNN`, no history.
- [x] [risks.md](risks.md) ~12: the event volume falls (~175 → ~62 sub events per game).
- [x] [possession-flow-rotation.puml](possession-flow-rotation.puml) was drawn in the design
      pass: confirm it matches what shipped, render it and look at the PNG.
- [x] [roadmap.md](roadmap.md): flip §3.25 to `[x]` with a few-line landing note citing #051.
- [x] Edit any #051 letter the build diverged from (B and K at least, if Step 7 re-tunes).
      Close `gametime-3m6` after `grep -rn gametime-3m6 docs/ CLAUDE.md`; `gametime-a0f`
      unblocks.

### Do NOT

- **Add a minimum-minutes timer**, or fixed sub moments (#051 B, G).
- **Lift the return threshold in the closing window** (variant L2: late subs ×1.40 vs a
  real ×1.15).
- **Draw RNG, move a draw, or make one conditional** (#051 H).
- **Let a forced sub respect the hold or the return threshold** (#051 I).
- **Change who comes in**: position groups and rotation order are `gametime-a0f`.
- **Re-tune the sit curve's values to chase foul-outs.** The lever is saturated
  (engine-traps); #051 changes when the decision is made, not how often it says yes.
- **Move `base-three`**, or tune anything else toward 3P% (call 3: a known gap).
- **Add rest at quarter breaks.** The engine has none, and the target counts break subs for
  that reason; adding it is its own change.

### Open at execution (builder's call, no design decision needed)

- How the period and the window reach `RotationState`: parameters on `advancePossession`, or
  a setter.
- Where the on-floor energy tally lives.
- Names of the two `PlayerGameState` fields.

### Verified facts (design pass, against code and data)

- `advancePossession(rng)` takes no period. `simulate()` holds `period`, `poss` and
  `pacedPossessions`, and runs `possessionsThisPeriod × 2` steps per period (50 in
  regulation). **Both** rotations step on every possession, so a team is checked ~200 times
  per game, about 4.2 steps per minute.
- Each step drains the on-floor five and rests the bench (`PlayerGameState`
  `drainForPossession` / `recoverForPossession`); then come the three draws, the technical,
  `replaceFouledOut` (full bench), `runFoulTroubleSub` and `runFatigueSubs` (at most one sub
  each, `rotationDepth` window).
- `foulTroubleFreshnessMargin` is read only in `runFoulTroubleSub`; no test names it.
- `application-nineties.properties` sets no energy, threshold or foul-trouble key.
- Check-outs are counted at `CalibrationHarness` ~331 and printed ~1176.
- **The source, for calibration.md's bullet**: ESPN's public summary endpoint, every
  completed season-type-2 game 2025-10-21 to 2026-04-12. The three All-Star games are
  excluded by team id; the Cup final is included, as in the foul rows. A `Substitution` play
  names the entering player, then the leaving one. Rebuilding each team's five from those
  plays reproduces box-score minutes within one minute for **100%** of player-games (mean
  error 0.25 min). 31.08 subs per team-game (sd 6.46, median 31); 4.77 of them logged at a
  period's starting clock; mean stint 6.91 min with lineups carried across periods
  (starters 7.47, 19.9 stints per team-game; bench 5.73, 16.2). Split at period ends, the
  stint is 4.78. In the last 4.8 min of regulation, real teams sub 0.62 times per minute
  against 0.54 over the rest (×1.15).

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Substitution selection**, blocked by this phase → `gametime-a0f`; **plus/minus** →
  `gametime-qs7` (does not wait on this phase, #051 K)
- **Held balls** → `gametime-dcr`; **event time vs `game.played_at`** → `gametime-vpe`
- **Historical summarization, retention and season-close rollups** → `gametime-1b1`
- **Seed roster history gap** → `gametime-6x9`
- **PER** → `gametime-bnp`
- **Per-player realism** (skill balance, seed data, against per-player season lines) →
  `gametime-9up`, [risks.md](risks.md)
- **Calibration targets, residuals and the rules for moving them** →
  [calibration.md](calibration.md), the source of truth
- **Engine traps and measured elasticities** → [engine-traps.md](engine-traps.md)
- **Open seams of a shipped engine sub-phase** → that entry's letters in
  [decisions.md](decisions.md): technicals **#032**, foul trouble and defender
  over-dispersion **#031**, the foul handoff **#047**, sub cadence **#051**
- **Chores and parked ideas** → beads (`bd ready`; `bd list --status deferred`)
- **Live risks** → [risks.md](risks.md). Phase 5 must read "Skill sensitivity is ~10× too
  steep" first.

**Standing facts (true every phase):**

- `CalibrationHarness` is disabled by default; run it with `-Dcalibration=true
  -DcalibrationSeed=NNNN` and judge the 5-seed mean. **Re-run after any `SimConfig`
  change.** The sim profile comes from the environment, `SPRING_PROFILES_ACTIVE=local,baseline`;
  the `-D` form does not reach the forked Surefire JVM. `baseline` must always be in the list
  (it carries all 64 tunables), and **order is positional**: putting it last lets it win and
  silently neutralizes an era profile. The report's effective-config dump catches that.
- **Do not touch `MAX_OFFENSIVE_RETENTIONS_PER_POSSESSION`'s baseline value** without its
  own recalibration pass (#034 B).
