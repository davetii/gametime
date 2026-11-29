# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.27 — group substitutions, EXECUTED (2026-11).** The fifth sub-phase
of the Phase 3 revisit, [decisions.md](decisions.md) **#053**. **Next session: the next design
pass** (`gametime-zii` meets the check interval; `gametime-asb` re-measures slot 1 at 37.04).
This page is rewritten then.

**The problem, in one line:** fatigue subs are checked every possession and one at a time,
so about 1.6% of subs come in groups, against a real 57% (about 20.9 sub moments per
team-game against the engine's 30.9).

---

## Design pass — how each question resolved

The reasoning behind #053's letters. Deleted when §3.27 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | Check interval and sub threshold? | #053 A, C | 7 and 68: Dave's call. The bead's 8 / 68 was measured on freshest-first selection; on top of #052, 68 at 8 lands 0.75 subs low, and 8 starves the closing window (Q3) |
| 2 | Does the closing window keep the interval? | #053 A, G | Yes, as the bead proposed: checking every step there makes 1.68× the late moments, against a real ~1.0× |
| 3 | Does the check count run across the game or restart each period? | #053 A, G | Across the game: Dave's call. A restart adds a check on each period's first step, +0.5–0.8 subs, and would need its own re-tune |
| 4 | Is the grouped share a TARGET or a ballpark? | #053 F | Ballpark, and sub moments with it: Dave's call. One interval sets both, so a TARGET would invite re-tuning the interval to chase one of them. Subs stays the TARGET |
| 5 | How do several players going out pair with incoming ones? | #053 B, H | Most tired first, each taking the first group match left: Dave's call, the one-at-a-time rule of #052 A. Ordering them to keep the most matches cuts fallbacks 16.5% → 12% and moves nothing else |
| 6 | When is the pool read? | #053 B | Once per check, before anyone leaves. Rebuilding it between swaps lets a starter pulled at this check take a `rotationDepth` window slot and push a rested bench player out |
| 7 | Forced subs and foul trouble | #053 D | Unchanged, every step (#051 D, I). Only the fatigue path waits for a check |
| 8 | Late offense/defense swaps; slot 1 | out of scope | `gametime-zii`; `gametime-asb` re-measures after this lands |

### Prototype measurements (throwaway, reverted)

Ten seeds, 1000–10000, on `main` at `6d6d599` (§3.26 merged). Base = no change. Variants
check fatigue subs every *i* steps with threshold *t*, no cap, one pool per check, most
tired first. "Moments" = a team's rotation steps with at least one sub (any cause), per
team-game. "Grouped" = subs made in a step with 2+ subs ÷ all subs. "Late" = moments per
step in the closing window ÷ moments per step over the whole game. "Fallback" is #052's
line. Standard errors: subs ±.02–.05, stints ±.01, grouped ±.1–.2, foul-outs ±.01–.02.

| Variant | Subs | Stint (S / B) | Energy | Moments | Grouped | Late | Fallback | Foul-outs | Slot 1 | Pts | FG% | 3P% |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| base | 31.13 | 6.66 (7.35 / 5.66) | 77.9 | 30.9 | 1.6% | 1.07 | 19.8% | 0.297 | 37.12 | 115.5 | 46.72 | 36.50 |
| i8 t62 | 26.49 | 7.63 (8.22 / 6.75) | 74.9 | 18.1 | 57.5% | | 17.3% | 0.270 | 37.08 | 115.5 | 46.69 | 36.42 |
| i8 t68 | 30.35 | 6.80 (7.40 / 5.92) | 77.7 | 19.8 | 61.9% | | 16.4% | 0.260 | 36.95 | 115.3 | 46.74 | 36.44 |
| i8 t69 | 30.98 | 6.68 (7.26 / 5.83) | 78.1 | 19.9 | 64.2% | 0.86 | 16.1% | 0.263 | 36.99 | 115.4 | 46.86 | 36.57 |
| i8 t70 | 31.60 | 6.56 (7.15 / 5.71) | 78.4 | 20.1 | 64.6% | | 15.5% | 0.277 | 37.01 | 115.4 | 46.89 | 36.65 |
| i7 t66 | 29.81 | 6.90 (7.51 / 6.03) | 77.2 | 20.1 | 57.6% | 1.08 | 16.3% | 0.244 | 36.77 | 115.7 | 46.73 | 36.55 |
| **i7 t68 (#053)** | **31.25** | **6.63 (7.28 / 5.71)** | **78.0** | **21.0** | **59.1%** | **1.10** | **16.5%** | **0.265** | **37.04** | **115.7** | **46.75** | **36.50** |
| i8 t68, every step late | 31.64 | 6.56 (7.16 / 5.70) | 78.1 | 21.8 | 55.7% | 1.68 | 17.2% | 0.283 | 36.90 | 115.2 | 46.68 | 36.36 |
| i7 t68, most matches | 31.35 | 6.61 (7.28 / 5.67) | 78.1 | 21.2 | 58.4% | 1.11 | 12.1% | 0.276 | 36.94 | 115.6 | 46.85 | 36.47 |
| i7 t68, restart per period | 31.78 | 6.54 (7.20 / 5.60) | 78.2 | 21.7 | 56.9% | 0.98 | 16.8% | 0.271 | 37.00 | 115.5 | 46.70 | 36.33 |
| real (2025-26) | 31.1 | 6.91 (7.47 / 5.73) | | 20.9 | 57% | ~1.0 | | 0.106 | 35.5 | 115.6 | 47.1 | 36.0 |

Read off it: without the re-tune the interval starves subs (i8 t62: 26.5). The threshold
then trades subs against stints exactly as `gametime-asb`'s table found, and slot 1 barely
moves (37.0 ± 0.1 in every variant). At neutral pace a period is 50 steps and the closing
window is Q4's last 20 (steps 180–199): a game-wide count at 8 checks at 184 and 192 only,
at 7 at 182, 189 and 196. That is why 8's late ratio drops to 0.86. Foul-outs ease about
0.03 in every variant. Real late subs run 1.15× the rest of the game (calibration.md);
the bead's data puts the late moments at the same rate per minute, with bigger groups.

---

## §3.27 execution plan (decisions.md #053 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 1–3
touch `SimConfig` and `RotationState`, so run the sim tests **alone** afterwards (CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: game outcomes change.** Every seeded game diverges at its first
delayed or grouped sub. Seeded tests re-baseline and that is expected; an **invariant** test
failing (five on the floor, check-out/check-in pairing, the draw count, never-below-5) is a
finding. Judge by **10-seed** means. Profile from the ENVIRONMENT; confirm
`Profiles: local,baseline` and all four reconciliation lines `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000 6000 7000 8000 9000 10000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [ ] Run the ten seeds **before any change**; keep the output. Expect the *base* row above
      to the decimal.

**Step 1 — the knobs (#053 A, C)**
- [ ] New tunable `sim.fatigue-check-interval` = 7: `private final int` + accessor,
      `@Positive`, no initializer; the value lives only in `application-baseline.properties`
      beside `sim.base-rotation-depth`.
- [ ] `sim.base-sub-energy-threshold` 62.0 → 68.0. `sim.starter-sub-threshold-bonus` stays 8.
- [ ] The tunable count moves 64 → **65** in its four places: `SimConfig`'s header comment,
      `baseline()`'s javadoc, its error message, `SimConfigProfileBindingTest.EXPECTED_TUNABLE`.
- [ ] Regenerate `docs/constants.md` (`mvn -f gametime-service/pom.xml -pl gametime-tools
      compile exec:java` from the repo root).

**Step 2 — the check (#053 A, D, E)**
- [ ] `RotationState` counts its own steps: every `advancePossession` call advances the
      count, and the fatigue path runs only when `count % fatigueCheckInterval == 0`, the
      game's first step included. One count for the whole game: no reset at a period, the
      closing window or overtime.
- [ ] Forced subs (`replaceFouledOut`) and the foul-trouble decision run every step,
      unchanged.
- [ ] ⚠ The three draws stay where they are, unconditional, every step (#051 H). The check
      reads a counter, never the RNG.

**Step 3 — every tired player at a check (#053 B)**
- [ ] `runFatigueSubs` takes every on-floor player below his threshold (today's
      `mostTiredCandidate` test), sorted by energy ascending, ties by squad index.
- [ ] Read the pool **once**, before the first swap: `softBench()` filtered to energy ≥
      `sim.sub-reentry-energy-threshold`. For each tired player in order:
      `replacementFor(him, what is left of the pool)`; swap only if the replacement is fresher
      than him; remove the replacement from the pool. A player with nobody left stays on.
- [ ] The swaps are recorded in the order made, so the check-outs and check-ins come out
      most tired first (#050 E). Drop "One swap per call" from the javadoc.

**Step 4 — tests**
- [ ] New cases (`RotationStateTest`): two tired players go out at one check; the more
      tired takes the first group match; with one rested player, only the most tired goes;
      a tired player stays on between checks and goes at the next; a starter pulled at this
      check does not take a window slot from a rested bench player (the pool is read once);
      a forced sub and a foul-trouble sit happen off a check; the closing window keeps the
      interval; a held player returns only at a check; the draw count per call is unchanged
      on and off a check; an interval of 1 checks every step.
- [ ] Re-check every case that steps more than once and expects a fatigue sub at a given
      call: `tiredStarterIsEventuallySubbedForFreshBench` (~262),
      `restedPlayerBecomesEligibleToReturn` (~278), `aFatigueReturnNeedsTheReentryThreshold`
      (~747), `aTiredPlayerStaysOnWhenNobodyIsRestedEnough` (~766),
      `theClosingWindowReleasesAHeldPlayer` (~789), `aFatigueSubIsRecordedOutThenInWithItsCause`
      (~1275), `aSubstitutedInPlayerHasTakenTheFloorBeforeAnyPossessionIsDrained` (~140),
      `aRestedStarterBeatsTheFirstBenchPlayer` (~1424). A test config with interval 1 keeps a
      case's meaning where the cadence is not what it tests.
- [ ] Full suite, then the sim tests alone. Re-baseline every seeded assertion that moves
      and list them in the commit message.

**Step 5 — report lines (#053 F)**
- [ ] Defined as the prototype measured them, so the #053 row compares: **sub moments** = a
      team's rotation steps with at least one swap, any cause, per team-game; **grouped
      share** = swaps made in a step with 2+ swaps ÷ all swaps; **late ratio** = closing-window
      moments per step ÷ moments per step over the game.
- [ ] Moments and grouped share print as ballparks with `(ballpark ~20.9)` / `(ballpark ~57%)`
      and the ESPN pbp 2025-26 source; the late ratio prints `no target`.
- [ ] The engine has to expose the counts. Follow `SubstitutionMix`'s path (tallied in
      `GameData`, out through `SimResult`). One team-step is one `drainSwaps()` in
      `PossessionEngine.emitSwaps`, and the loop knows `closing` there. No static counters.

**Step 6 — measure (#053 G)**
- [ ] Ten seeds after; the bold **#053** row above is the expected landing (±noise). No
      re-tune.
- [ ] Subs outside about 30.9–31.6 is a finding: stop and look before touching a threshold.
- [ ] `mvn install` (the JaCoCo gate).

**Step 7 — docs**
- [ ] [game.md](game.md) *Rotation*: the fatigue-sub line (~184–190) says the check runs
      every `sim.fatigue-check-interval` steps, and every tired player goes at once, most
      tired first, from one pool. The draws line (~170) is unchanged. No `#NNN`, no history.
- [ ] [coach.md](coach.md) ~40 and ~70: `substitutionAggressiveness` still scales the
      threshold; say the check is a fixed interval that no coach attribute sets.
- [ ] [possession-flow-rotation.puml](possession-flow-rotation.puml) was drawn in the design
      pass: confirm it matches what shipped, render it and look at the PNG.
- [ ] [possession-flow-model.md](possession-flow-model.md) §3.5 block (~65): a §3.27 line on
      the counter, the one pool and the order, as §3.26's line does.
- [ ] [calibration.md](calibration.md): two new `ballpark (sourced)` rows, sub moments 20.9
      and grouped share 57%, with a line in *Sources* (same ESPN play-by-play as the
      substitutions row); re-measure the Current column for subs, stints, foul-outs and the
      new rows at 5 seeds 1000–5000 and re-date it. The substitutions row's rule names the
      check interval with the energy rates.
- [ ] [engine-traps.md](engine-traps.md): the closing window's check count depends on how
      the interval lines up with the period (8: two checks, 7: three); and rebuilding the
      pool between swaps lets a pulled starter take a window slot (#053 B, G).
- [ ] [roadmap.md](roadmap.md): flip §3.27 to `[x]` with a few-line landing note citing #053.
- [ ] [CLAUDE.md](../CLAUDE.md): *Current state* names §3.27; the tunable count reads
      **65 tunables / 30 statics**.
- [ ] Edit any #053 letter the build diverged from (G at least, with the 10-seed landing).
      Close `gametime-adz` after `grep -rn gametime-adz docs/ CLAUDE.md`.

### Do NOT

- **Check fatigue subs off the interval**, in the closing window or anywhere else (#053 A).
- **Reset the count** at a period or at the closing window (#053 A).
- **Rebuild the pool between swaps** at a check (#053 B).
- **Reorder the outgoing players to find more matches** (#053 H).
- **Delay a forced sub or a foul-trouble decision** to a check (#053 D).
- **Draw RNG, move a draw, or make one conditional** (#051 H).
- **Re-tune toward grouped share or sub moments**: they are ballparks (#053 F). Slot 1 and
  3P% stay accepted gaps (#051 K, `gametime-asb`).

### Open at execution

- Where the step count lives (a field in `RotationState` is the prototype's shape) and
  whether `GameData` or `PossessionEngine` tallies moments: the builder's call, within
  Step 5's definitions.

### Verified facts (design pass, against code and data)

- `advancePossession` (`RotationState` ~171) drains and recovers energy, takes its three
  draws, then runs `replaceFouledOut`, `runFoulTroubleSub` and `runFatigueSubs` in that order.
  `PossessionEngine` (~89) calls it for home then away on every step, after `setClock`
  (~85), and drains each team's swaps once per step in `emitSwaps` (~177).
- `runFatigueSubs` (~361) makes at most one swap: `mostTiredCandidate` (~389) picks one
  player, `replacementFor` (~449) picks from `softBench()` (~475) filtered to the re-entry
  threshold.
- `bench()` is squad order, starters first, so a starter just pulled sits at the front of
  `benchWithinDepth()` (~468) and takes a window slot; `sim.base-rotation-depth` is 4.
- Steps: `sim.default-possessions-per-period` 25 → 50 steps per period at neutral pace
  (pace scales it); the closing window is `round(0.10 × paced × 2 × 4)` = 20 steps of Q4,
  plus all overtime (`sim.ot-possessions-per-period` 5 → 10 steps).
- Today 1.6% of subs are grouped, all from a forced or foul-trouble swap landing on the
  same step as a fatigue swap.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Late-game offense/defense swaps** → `gametime-zii` (meets the check interval in the
  closing window); **top-minutes slot** → `gametime-asb` (re-measure after this lands);
  **plus/minus** → `gametime-qs7`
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
  **#052**
- **Chores and parked ideas** → beads (`bd ready`; `bd list --status deferred`)
- **Live risks** → [risks.md](risks.md). Phase 5 must read "Skill sensitivity is ~10× too
  steep" first.

**Standing facts (true every phase):**

- `CalibrationHarness` is disabled by default; run it with `-Dcalibration=true
  -DcalibrationSeed=NNNN` and judge the 5-seed mean. **Re-run after any `SimConfig`
  change.** The sim profile comes from the environment, `SPRING_PROFILES_ACTIVE=local,baseline`;
  the `-D` form does not reach the forked Surefire JVM. `baseline` must always be in the list
  (it carries all 65 tunables), and **order is positional**: putting it last lets it win and
  silently neutralizes an era profile. The report's effective-config dump catches that.
- **Do not touch `MAX_OFFENSIVE_RETENTIONS_PER_POSSESSION`'s baseline value** without its
  own recalibration pass (#034 B).
