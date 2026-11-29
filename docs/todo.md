# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.28 — late defensive swaps, EXECUTED (2026-11).** The sixth sub-phase
of the Phase 3 revisit, [decisions.md](decisions.md) **#054**. **Next session: the next design
pass** (`gametime-nj4` is what holds this rule's count down; `gametime-zcv` keeps the other
strategic swaps). This page is rewritten then.

**The problem, in one line:** real coaches swap a defender in for one possession and back
out again late in close games, a footprint of 0.052 quick in-out reversals per minute in the
last ~5 minutes against 0.008 elsewhere; the engine's rotation has no idea which end its team
plays next and makes none.

---

## Design pass — how each question resolved

The reasoning behind #054's letters. Deleted when §3.28 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | How does the rotation learn who attacks next, without reordering the RNG? | #054 C | Possessions strictly alternate, so it is known before `advancePossession` on every step but a tip step: Q2–Q4 open on the arrow, which needs no draw. On a tip step (Q1's first, each OT's first) it is unknown and nothing strategic happens. The jump-ball draw does not move |
| 2 | Closing window only, or a score condition too? | #054 A | Dave's call: the closing window **and** within 10 points. The margin reaches `setClock` the same way, from `GameData`'s score, no RNG. Any score lands the real rate today but swaps in blowouts; a 10-minute window adds no close possessions (9.5% / 16.5% within 5 / 10 either way) and puts swaps where real ones are rare |
| 3 | Which coach attribute? | #054 B | Dave's call: a **new** one, `matchupAggressiveness`, rather than overloading `substitutionAggressiveness` |
| 4 | Defense and offense composites | #054 D | Defense-initiated only (Dave's call), so only a defense composite: the mean of all five defensive skills (Dave's call). `individualDefense` alone measured the same rates |
| 5 | Who may come in | #054 D | Default, accepted: the `rotationDepth` window, a shared position group, no fallback, no rest bar (Dave's call: the rest bar loses 38% of fired rolls) |
| 6 | Swap-back; the fatigue check, foul-trouble holds and forced subs | #054 E | Default, accepted: the next attacking step, no roll, margin ignored; dropped if a forced or fatigue sub broke the pair. Runs after the fatigue check so a check never undoes a swap-back in the same step. Foul-trouble holds are off in the window (#051 F) |
| 7 | RNG | #054 F | Dave's call: a 4th unconditional draw. Reusing the foul-trouble roll (unread in the window) was measured and declined |
| 8 | CHECK_OUT causes | #054 G | Default, accepted: `DEFENSIVE_SWAP` / `OFFENSIVE_SWAP`. Bare `DEFENSIVE`/`OFFENSIVE` are already `REBOUND` outcomes |
| 9 | The reversal instrument | #054 H | Dave's call: ballpark (sourced). The engine lands ~1/6 of real until `gametime-nj4` |
| 10 | Does `gametime-zii` absorb `gametime-zcv`? | — | **Narrows it.** zii takes one of zcv's list (late matchup swaps) and the first situation awareness (who attacks next, the margin). Going small, hot hand, closing lineups, garbage time and score-aware rotation stay parked there |

### Prototype measurements (throwaway, reverted)

Ten seeds, 1000–10000, on `main` at `d9de633` (§3.27 merged). The swap rule as #054 states
it, with `substitutionAggressiveness` standing in for the new attribute (same f, a different
40 values). "Reuse" rows read the foul-trouble roll instead of a 4th draw, so each game is
identical to *base* until its first swap: a clean diff of the mechanic alone. "4th draw" rows
compare to the *draw-only* control. Reversals: A out for B, then B out for A within 60 s of
game clock (14.4 s per regulation step at neutral pace, 30 s in overtime), per team-minute,
by where the second swap falls. Standard errors: subs ±.02–.05, stints ±.01, foul-outs
±.01–.02, points ±.3.

**Guard rails** (the rows that must not move):

| Variant | Subs | Stint (S / B) | Moments | Grouped | Late | Foul-outs | Slot 1 | Pts | FG% | 3P% |
|---|---|---|---|---|---|---|---|---|---|---|
| base (§3.27) | 31.25 | 6.63 (7.28 / 5.71) | 21.0 | 59.1% | 1.09 | 0.265 | 37.04 | 115.7 | 46.75 | 36.50 |
| reuse, any score | 31.68 | 6.55 (7.20 / 5.63) | 21.4 | 58.4% | 1.26 | 0.261 | 37.03 | 115.6 | 46.74 | 36.55 |
| reuse, within 10 | 31.30 | 6.62 (7.27 / 5.70) | 21.1 | 59.0% | 1.11 | 0.265 | 37.03 | 115.7 | 46.74 | 36.52 |
| draw-only control | 31.19 | 6.65 (7.28 / 5.74) | 21.0 | 59.0% | 1.09 | 0.297 | 37.06 | 114.7 | 46.47 | 35.98 |
| **4th draw, within 10 (#054)** | **31.25** | **6.64 (7.27 / 5.73)** | **21.0** | **58.9%** | **1.11** | **0.296** | **37.05** | **114.7** | **46.47** | **35.99** |
| real (2025-26) | 31.1 | 6.91 (7.47 / 5.73) | 20.9 | 57% | ~1.0 | 0.106 | 35.5 | 115.6 | 47.1 | 36.0 |

**The swaps** (per team-game unless marked):

| Variant | Swaps | Reversals late /min (per tg) | Elsewhere /min |
|---|---|---|---|
| base · draw-only control | — | 0.0021 (0.011) · 0.0013 (0.007) | 0.0019 · 0.0018 |
| reuse, any score, p .025 | 0.237 | 0.056 (0.273) | 0.0019 |
| reuse, within 5, p .025 | 0.015 | 0.0059 (0.029) | 0.0019 |
| reuse, within 10, p .025 | 0.029 | 0.0089 (0.043) | 0.0019 |
| reuse, within 5, p .37 | 0.260 | 0.077 (0.375) | 0.0019 |
| reuse, any score, gain ≥ 2 | 0.197 | 0.047 (0.226) | 0.0019 |
| reuse, any score, offense too (p .0125 each) | 0.247 | 0.058 (0.281) | 0.0019 |
| reuse, any score, `individualDefense` only | 0.239 | 0.055 (0.268) | 0.0019 |
| reuse, any score, before the fatigue check | 0.238 | 0.057 (0.276) | 0.0019 |
| reuse, any score, rested to 95 | 0.155 | 0.036 (0.176) | 0.0019 |
| 4th draw, any score, p .025 | 0.231 | 0.052 (0.255) | 0.0018 |
| 4th draw, 10-min window, any score, p .0125 | 0.226 | 0.027 last 5 · 0.029 min 10–5 | 0.0014 |
| **4th draw, within 10, p .025 (#054)** | **0.034** | **0.0087 (0.043)** | **0.0018** |
| real (ESPN pbp 2025-26) | — | 0.052 (~0.26) | 0.008 |

Read off it:

- **The 4th draw is noise of its own.** Taken and never used, it moves the 10-seed means by
  −1.0 points, −0.28 FG%, −0.52 3P% and +0.03 foul-outs: different games, not a mechanic.
  The #054 row matches the draw-only control on every guard rail. Compare to the control.
- **The rule is cheap where it acts.** Against base on the same games (reuse rows), even
  0.24 swaps per team-game move nothing but subs (+0.43), stints (−0.08: each swap adds two
  short stints) and the late ratio (1.09 → 1.26).
- **The margin is what holds the count down.** In the closing window 9.5% of a team's
  defensive steps are within 5 points and 16.5% within 10, the same as with 10 minutes left.
  That is `gametime-nj4`'s symptom, not this rule's. Any score at p .025 lands the real
  late rate almost exactly.
- **The shape variants are interchangeable**: the composite, the order around the fatigue
  check and the direction land the same rates. Only the rest bar (38% of fired rolls find
  nobody) and a gain floor change the count.
- The engine already makes ~0.002 reversals per minute without the rule, late and elsewhere
  alike (not traced; well under real's 0.008 elsewhere).

---

## §3.28 execution plan (decisions.md #054 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 2–4
touch `SimConfig`, `RotationState` and `PossessionEngine`, so run the sim tests **alone**
afterwards (CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: every seeded game changes.** The 4th draw shifts every later
number in the stream (#054 F). Every seeded assertion re-baselines and that is expected; an
**invariant** test failing (five on the floor, check-out/check-in pairing, the draw count,
never-below-5, points reconciliation) is a finding. Judge by **10-seed** means against the
**draw-only control** (Step 3), never against the §3.27 base. Profile from the ENVIRONMENT;
confirm `Profiles: local,baseline` and all four reconciliation lines `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000 6000 7000 8000 9000 10000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [ ] Run the ten seeds **before any change**; keep the output. Expect the *base* row above
      to the decimal.

**Step 1 — the coach attribute (#054 B)**
- [ ] Append to `release.1.0.4.game.sql` (after `1.04.1-triggers`; never edit a changeset that
      ran): `1.04.9` adds `matchup_aggressiveness SMALLINT` to `gametime.coach` (nullable, no
      `dbms` gate); `1.04.10` sets it for the 40 seeded coaches (ids 2–41) with one `UPDATE`
      each.
- [ ] The 40 values: drawn **once**, spread like the other four attributes (mean ~10, sd
      ~3.3, range ~3–17), written into the changeset as literals and never re-drawn.
- [ ] ⚠ **Do not edit `coach.csv`**: `release.1.0.1.coach.dataload.xml`'s `loadData` has run,
      and changing its CSV changes that changeset's checksum.
- [ ] `CoachEntity` field; `EntityMapper` (~288) maps it; `yml/gametime.yaml`'s `Coach`
      schema (~479) gains `matchupAggressiveness` (integer, int32, "Decision-making attribute
      (1-20, avg 10). How readily a defender is swapped in late in a close game."). ⚠ Use a
      `>-` block scalar if the description wraps (engine-traps.md).
- [ ] `CoachModifiers` gains `matchupAggressivenessFactor` via `config.coachModifier(...)`;
      neutral 1.0.

**Step 2 — the knobs (#054 B)**
- [ ] New tunable `sim.defensive-swap-probability` = 0.025: `private final double` + accessor,
      no initializer; the value lives only in `application-baseline.properties`, beside
      `sim.fatigue-check-interval`.
- [ ] New static `SimConfig.DEFENSIVE_SWAP_MARGIN = 10` (`public static final int`), beside
      `CLOSING_WINDOW_FRACTION`.
- [ ] The tunable count 65 → **66** in its four places (`SimConfig`'s header comment,
      `baseline()`'s javadoc, its error message, `SimConfigProfileBindingTest.EXPECTED_TUNABLE`);
      statics 30 → **31** wherever they are counted.
- [ ] Regenerate `docs/constants.md` (`mvn -f gametime-service/pom.xml -pl gametime-tools
      compile exec:java` from the repo root).

**Step 3 — the draw, then the control run (#054 F)**
- [ ] In `advancePossession`, a 4th `rng.nextDouble()` **directly after** `committerRoll`
      (~183), unconditional, every call, before anything reads it. This is the position the
      prototype measured; anywhere else and the control row will not reproduce.
- [ ] With the draw in and nothing reading it, run the ten seeds: expect the **draw-only
      control** row to the decimal. This is the run every later number compares to.

**Step 4 — the clock (#054 C)**
- [ ] `PossessionEngine.simulate`, before `advancePossession` (~89): compute who attacks this
      step. Unknown (null) on a tip step, `poss == 0` in period 1 or any overtime. Q2–Q4's
      `poss == 0` comes from the arrow (`homeWonOpeningTip == (period % 2 == 1)`, as ~107
      computes it); every other step from `(poss % 2 == 0) == homeStartsPeriod`.
- [ ] The team's margin: its own score minus the opponent's, read from `GameData` before the
      step.
- [ ] Both reach `RotationState` through `setClock` (home and away each get their own view).
      ⚠ No draw moves: the tip's roll stays where it is (~100).

**Step 5 — the rule (#054 A, D, E, G)**
- [ ] After the fatigue check in `advancePossession`, only in the closing window and only
      when who-attacks is known:
  - A **live pair** (the defender on the floor, the player he replaced on the bench and not
    disqualified): if the team attacks next, swap back (no roll, margin ignored), cause
    `OFFENSIVE_SWAP`; if it defends again, leave the defender on. A broken pair is dropped.
  - **No pair**, the team defends next, `|margin| ≤ DEFENSIVE_SWAP_MARGIN`, and the roll <
    `defensiveSwapProbability × matchupAggressivenessFactor`: over every on-floor player who
    is not disqualified and every eligible player in `softBench()` sharing a group with him,
    take the pair with the largest `defense composite(in) − defense composite(out)`, if
    positive; cause `DEFENSIVE_SWAP`. No match, no swap.
- [ ] The defense composite on `PlayerGameState`: `(individualDefense + rimProtection +
      shotContest + stealing + defenseRebound) / 5`. Derived, never stored.
- [ ] Ties: the first found in on-floor order, then squad order (the prototype's strict `>`).
- [ ] The two cause constants beside `FATIGUE_OUTCOME` in `PossessionEngine`. The swap goes
      through `swap(...)`, so it is drained and emitted like any other.

**Step 6 — tests**
- [ ] `RotationStateTest`: a swap happens only in the window, only when defending next, only
      within the margin, only on a roll below the chance; the coach factor scales it; the
      largest-gain pair is taken and must share a group; no match → no swap; held players are
      eligible in the window; the swap-back happens on the next attacking step whatever the
      margin; a fouled-out defender or a returned original drops the pair; nothing happens on
      a tip step; the draw count is **four** per call on every path.
- [ ] `PossessionEngineTest`: who-attacks is right on every step of a period (arrow periods,
      tip periods, overtime); the two causes are emitted as `CHECK_OUT` then `CHECK_IN`;
      replaying the log puts five on the floor.
- [ ] `CoachModifiersTest`, `EntityMapperTest`: the new attribute and its factor.
- [ ] Full suite, then the sim tests alone. Re-baseline every seeded assertion that moves and
      list them in the commit message.

**Step 7 — report line (#054 H)**
- [ ] **Reversals**: a team's swap of A out for B followed by B out for A within 60 s of game
      clock (seconds per step = 720 ÷ regulation steps per period, 300 ÷ overtime steps per
      period), counted where the second swap falls, per team-minute, closing window and
      elsewhere. Print `(ballpark ~0.052 late / ~0.008 elsewhere — ESPN pbp 2025-26)`.
- [ ] Add `DEFENSIVE_SWAP` and `OFFENSIVE_SWAP` to the Check-outs line's cause list.
- [ ] Follow `SubstitutionMix`'s path (tallied in `GameData`, out through `SimResult`). No
      static counters.

**Step 8 — measure (#054 I)**
- [ ] Ten seeds after; the bold **#054** rows above are the expected landing (±noise; the new
      attribute's 40 values make the swap count land near, not to the decimal). No re-tune.
- [ ] Guard rails outside noise of the draw-only control, or swaps outside ~0.02–0.05 per
      team-game, is a finding: stop and look before touching a constant.
- [ ] `mvn install` (the JaCoCo gate).

**Step 9 — docs**
- [ ] [game.md](game.md) *Rotation*: the draws line says **four**, naming the swap roll; a new
      bullet for the defensive swap (when, who, the swap back, the tip step). No `#NNN`.
- [ ] [coach.md](coach.md): `matchupAggressiveness` in the attribute table and the effects
      block; a rule line; *Not yet modelled* keeps "matchup targeting" only for what is left.
- [ ] [game-events.md](game-events.md): the `CHECK_OUT` row gains `DEFENSIVE_SWAP` ·
      `OFFENSIVE_SWAP` and what each means.
- [ ] [possession-flow-rotation.puml](possession-flow-rotation.puml) was drawn in the design
      pass: confirm it matches what shipped, render it and look at the PNG.
- [ ] [possession-flow-model.md](possession-flow-model.md) §3.5 block: a §3.28 line, as
      §3.27's.
- [ ] [calibration.md](calibration.md): a `ballpark (sourced)` row for reversals, late and
      elsewhere, with its *Sources* line; its rule names `gametime-nj4` as why it sits low.
      Re-measure the Current column at 5 seeds 1000–5000 (every row moves with the reshuffle)
      and re-date it.
- [ ] [engine-traps.md](engine-traps.md): a new draw reshuffles every seeded game (~1 point
      on 10-seed means): compare to a draw-only control; the close-game share caps any
      margin-gated rule (→ `gametime-nj4`); the knob → `#NNN` index gains
      `defensive-swap-probability`, `DEFENSIVE_SWAP_MARGIN` → **#054**.
- [ ] [roadmap.md](roadmap.md): flip §3.28 to `[x]` with a few-line landing note citing #054.
- [ ] [CLAUDE.md](../CLAUDE.md): *Current state* names §3.28; the counts read **66 tunables /
      31 statics**.
- [ ] Edit any #054 letter the build diverged from (I at least, with the 10-seed landing).
      Close `gametime-zii` after `grep -rn gametime-zii docs/ CLAUDE.md`.

### Do NOT

- **Put the 4th draw anywhere but straight after `committerRoll`, or make it conditional**
  (#054 F, #051 H).
- **Compare a landing to the §3.27 base**: the reshuffle alone moves points ~1.0 (#054 F).
- **Move the tip's draw** to learn who attacks on a tip step (#054 C).
- **Gate the swap-back on the margin or a roll** (#054 E).
- **Fall back to a cross-group or unrested-pool player**, or widen the pool past
  `rotationDepth` (#054 D).
- **Edit `coach.csv`** or any changeset that has run (CLAUDE.md).
- **Raise the swap chance to chase the reversal ballpark** (#054 H): the gap is
  `gametime-nj4`'s.
- **Widen the closing window** for this rule (#054 I) or touch `CLOSING_WINDOW_FRACTION`.

### Open at execution

- How the clock reaches `RotationState`: one wider `setClock` or a second setter. The
  builder's call.
- Where the reversal tally lives (`GameData` vs `PossessionEngine`), within Step 7's
  definition.
- The 40 attribute values (Step 1's rule).

### Verified facts (design pass, against code)

- `advancePossession` (`RotationState` ~174) drains and recovers, draws `foulTroubleRoll`,
  `technicalRoll`, `committerRoll` (~181–183), resolves the technical, then
  `replaceFouledOut`, `runFoulTroubleSub` and, every `fatigueCheckInterval` steps,
  `runFatigueSubs` (~188). In the closing window `runFoulTroubleSub` (~278) records the
  decision and returns before reading its roll (~284).
- `PossessionEngine.simulate` calls `setClock` (~85) then `advancePossession` for home then
  away (~89–90) **before** the tip (~97–108); `homeOnOffense` (~110) is `(poss % 2 == 0) ==
  homeStartsPeriod`. Q2–Q4's `homeStartsPeriod` is the arrow, deterministic; Q1 and overtime
  set it from the tip's roll (~100).
- Steps strictly alternate offense, whatever happens in the possession (retentions stay
  inside `resolvePossession`'s loop).
- The closing window is the last 20 regulation steps at neutral pace (4.8 min) plus all of
  overtime (`closingWindowSteps` ~159); a regulation step is 14.4 s of game clock, an
  overtime step 30 s.
- `CoachModifiers.from` builds five factors with `config.coachModifier` /
  `rotationModifier` (identical): `1 + 0.20 × (attr − 10) / 10`, null → 1.0.
- `gametime.coach` (release.1.0.1.sql ~15) holds the five attributes as `SMALLINT`; the 40
  seeded coaches are ids 2–41, loaded by the `load-coaches` `loadData` changeset.
- `swap(...)` (~388) marks the incoming player as having taken the floor and records the
  swap; `PossessionEngine.emitSwaps` emits each as `CHECK_OUT` (cause) then `CHECK_IN`
  `SUBSTITUTE`.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Skill sensitivity, and why late games are rarely close** → `gametime-nj4`,
  [risks.md](risks.md)
- **Other strategic substitutions** (going small, hot hand, closing lineups, garbage time,
  score-aware rotation) → `gametime-zcv`, narrowed by #054
- **Top-minutes slot** → `gametime-asb`; **plus/minus** → `gametime-qs7`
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
  over-dispersion **#031**, the foul handoff **#047**, sub cadence **#051**, who comes in
  **#052**, the check interval **#053**
- **Chores and parked ideas** → beads (`bd ready`; `bd list --status deferred`)
- **Live risks** → [risks.md](risks.md). Phase 5 must read "Skill sensitivity is ~10× too
  steep" first.

**Standing facts (true every phase):**

- `CalibrationHarness` is disabled by default; run it with `-Dcalibration=true
  -DcalibrationSeed=NNNN` and judge the 5-seed mean. **Re-run after any `SimConfig`
  change.** The sim profile comes from the environment, `SPRING_PROFILES_ACTIVE=local,baseline`;
  the `-D` form does not reach the forked Surefire JVM. `baseline` must always be in the list
  (it carries all 66 tunables), and **order is positional**: putting it last lets it win and
  silently neutralizes an era profile. The report's effective-config dump catches that.
- **Do not touch `MAX_OFFENSIVE_RETENTIONS_PER_POSSESSION`'s baseline value** without its
  own recalibration pass (#034 B).
