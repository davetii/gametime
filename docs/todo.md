# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.26 — substitution selection, EXECUTED (2026-11).** The fourth sub-phase
of the Phase 3 revisit, [decisions.md](decisions.md) **#052**. **Next session: the next design
pass** (`gametime-adz` and `gametime-zii` are unblocked). This page is rewritten then.

**The problem, in one line:** the bench player who comes in is whoever is freshest, whatever
his position, so a point guard can be replaced by a center (44% of swaps cross from a
guards-only to a bigs-only position, or the reverse).

---

## Design pass — how each question resolved

The reasoning behind #052's letters. Deleted when §3.26 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | One swap at a time, or a rule about the whole five (≥1 guard, ≥1 big)? | #052 A | One at a time: Dave's call. A lineup rule was judged too complex for what it adds |
| 2 | Do foul-outs and ejections follow the rule? | #052 C, E | Yes: Dave's call. The fallback keeps #051 I true: a disqualified player is still replaced whenever anyone is eligible |
| 3 | Does the group match look past the coach's `rotationDepth` window? | #052 D | No: Dave's call, "the coach's decisions". VAN's first four bench players (FC FC F F) hold no guard, so a tired guard there gets a big |
| 4 | Among the matches, freshest or rotation order? | #052 B | Rotation order: Dave's call. Starters carry no `rotationOrder`, so it means squad order, which keeps rested starters returning first (#023 C) |
| 5 | Does the "fresher than the tired player" check stay? | kept at execution | It cannot fail while the return threshold sits above the sub threshold; kept as a guard, it costs nothing |
| 6 | What counts as success? | #052 G | Watch-only lines (fallback share, cross-group share, floors without a guard or a big): Dave's call. Nothing real says how often a coach should break position, so any target would be invented. The guard rails judge it |
| 7 | When a player returns | out of scope | #051 owns it (#051 C), the return threshold included |
| 8 | Players coming in together; late-game offense/defense swaps | out of scope | `gametime-adz`, `gametime-zii` |

### Prototype measurements (throwaway, reverted)

Ten seeds, 1000–10000. Base = `main` at `49a00a9`. "Fallback" is the share of subs where
nobody in the pool shared a group; "cross" is the share of subs between positions with no
group in common; "no G / no B" is the share of possessions with no guard-group or no
big-group player on the floor. ± is the standard error of the 10-seed mean.

| Variant | Subs | Stint (S / B) | Energy | Fallback | Cross | No G / no B | Foul-outs | Slot 1 / 9 / 10 | Pts | FG% | 3P% |
|---|---|---|---|---|---|---|---|---|---|---|---|
| base | 30.61 ±.03 | 6.75 (7.49 / 5.70) | 78.1 | — | 44.4% | 1.3% / 0.1% | 0.268 ±.013 | 37.29 / 15.4 / 5.3 | 115.7 | 46.90 | 36.73 ±.16 |
| **#052** | **31.13 ±.04** | **6.66 (7.35 / 5.66)** | 77.9 | **19.8%** | **19.8%** | 1.1% / 0.1% | 0.297 ±.008 | 37.12 / 16.5 / 7.6 | 115.5 | 46.72 | 36.50 ±.18 |
| built | 31.13 ±.04 | 6.66 (7.35 / 5.66) | 77.9 | 19.8% | 19.8% | 1.1% / 0.1% | 0.297 ±.008 | 37.12 / 16.5 / 7.5 | 115.5 | 46.72 | 36.50 ±.18 |
| real (2025-26) | 31.1 | 6.91 (7.47 / 5.73) | | | | | 0.106 | 35.5 / — / — | 115.6 | 47.1 | 36.0 |

Read off it: every cross-group sub is now a fallback. Subs move toward target, slot 1 eases
slightly, and the deep bench (slots 9–10) picks up minutes because squad order reaches past
the freshest player. Foul-outs rise 0.03, about two standard errors: watch it at execution.
Only one team (VAN) lacks a guard in its first four bench players, so the ~20% fallback comes
from how few bench players are rested at once, not from rosters.

---

## §3.26 execution plan (decisions.md #052 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 1–2
touch `RotationState` and `PlayerGameState`, so run the sim tests **alone** afterwards
(CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: game outcomes change.** Every seeded game diverges from its first
changed sub. Seeded tests re-baseline and that is expected; an **invariant** test failing
(five on the floor, check-out/check-in pairing, the draw count, never-below-5) is a finding.
Judge by **10-seed** means. Profile from the ENVIRONMENT; confirm `Profiles: local,baseline`
and all four reconciliation lines `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000 6000 7000 8000 9000 10000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [x] Run the ten seeds **before any change**; keep the output. Expect the *base* row above
      to the decimal.

**Step 1 — position groups (#052 A, F)**
- [x] Each `PlayerGameState` knows its groups, derived once from `Player.position` at
      construction: GUARDS `PG CG SG W SF` · FORWARDS `W SF F PF FC` · BIGS `PF F FC C`.
      Shape is the builder's call (an enum set, a bitmask, a small `PositionGroup` enum).
- [x] A null position occurs only in test fixtures (`TestPlayerFactory.createRotationPlayer`
      sets none; every seed player has one). Suggested: it matches every group, so the
      existing rotation tests keep their meaning.
- [x] No `SimConfig` change: the groups are the model's shape, not a knob, and no tunable or
      static is added. `docs/constants.md` does not need regenerating unless `SimConfig`'s
      line numbers move.

**Step 2 — one selector for every path (#052 B, C, D, E)**
- [x] Replace `freshestEligibleBench(pool)` at its three call sites (`replaceFouledOut`,
      `runFoulTroubleSub`, `runFatigueSubs`) with one selector taking the player going out
      and the path's pool, unchanged: `eligible(pool)` → those sharing a group with him →
      the lowest squad index; **none → today's freshest eligible in the same pool**.
- [x] The pools do not change: the `rotationDepth` window less the held (and rested to
      `sim.sub-reentry-energy-threshold` for fatigue); the full bench for forced subs.
- [x] ⚠ The three draws stay where they are, unconditional, every possession (#051 H).

**Step 3 — tests**
- [x] New cases (`RotationStateTest`, players with explicit positions): a group match beats
      a fresher cross-group player; among matches, a rested starter beats the first bench
      player, and bench order beats energy; no match → the freshest eligible in the pool;
      a forced sub takes a group match from beyond the window and, with only cross-group
      players eligible, still replaces him; a foul-trouble sub follows the groups; a
      VAN-shaped squad (no guard in the window) falls back; a W or SF matches both guards
      and forwards; the draw count per call is unchanged.
- [x] Re-check the cases built on freshest-first: `tiredStarterIsEventuallySubbedForFreshBench`
      (~262), `restedPlayerBecomesEligibleToReturn` (~278),
      `deeperRotationUsesMoreBenchPlayers` (~300), `forcedSubDrawsFromFullRosterBeyondRotationDepth`
      (~372), `foulTroubleSubDrawsOnlyFromTheRotationDepthWindow` (~686),
      `forcedSwapsInOneCallAreRecordedInFloorOrderWithTheirCauses` (~1312).
- [x] Full suite, then the sim tests alone. Re-baseline every seeded assertion that moves and
      list them in the commit message.

**Step 4 — report lines (#052 G)**
- [x] One harness line, watch-only (`no target`), defined as the prototype measured it so
      the #052 row compares: **fallback share** = subs where nobody in the pool shared a
      group ÷ all subs made (every path, forced included); **cross-group share** = subs whose
      two players share no group ÷ all subs made; **no guard / no big** = rotation steps
      (per team, sampled after that step's subs) whose five hold no GUARDS-group / no
      BIGS-group player ÷ all steps.
- [x] The engine has to expose the counts. Follow on-floor energy's path: tallied in
      `GameData`, handed out through `SimResult` by `GameSimulator` (~161). The prototype's
      static counters are not the shape to ship.

**Step 5 — measure (#052 H)**
- [x] Ten seeds after; the bold **#052** row above is the expected landing (±noise). No
      re-tune.
- [x] Foul-outs landed +0.03 in the prototype. A 10-seed landing above ~0.32 is a finding:
      stop and look before touching any foul constant.
- [x] `mvn install` (the JaCoCo gate).

**Step 6 — docs**
- [x] [game.md](game.md) *Rotation*: the fatigue-sub line (~177–183, "replaced by the
      freshest bench player") and the forced and foul-trouble lines (~203, ~213) state the
      group rule, squad order and the fallback. No `#NNN`, no history.
- [x] [coach.md](coach.md) ~83 and [roster.md](roster.md) ~130–132 and ~145: who comes in
      now reads position and `rotationOrder`; roster.md's "a lopsided roster is punished by
      the game engine" becomes what is true (it falls back to another group within the
      coach's window).
- [x] [possession-flow-rotation.puml](possession-flow-rotation.puml) was drawn in the design
      pass: confirm it matches what shipped, render it and look at the PNG.
- [x] [calibration.md](calibration.md): re-measure the Current column for subs, stint length
      and foul-outs at 5 seeds 1000–5000 and re-date it. No new row: the #052 G lines are
      watch-only.
- [x] [engine-traps.md](engine-traps.md): the fallback share is set by how few bench players
      are rested at once, not by roster gaps; the floor's mix barely moves (#052 H).
- [x] [roadmap.md](roadmap.md): flip §3.26 to `[x]` with a few-line landing note citing #052.
- [x] [CLAUDE.md](../CLAUDE.md)'s *Current state* line still names §3.24: make it §3.26.
- [x] Edit any #052 letter the build diverged from (H at least, with the 10-seed landing).
      Close `gametime-a0f` after `grep -rn gametime-a0f docs/ CLAUDE.md`; `gametime-zii`
      unblocks.

### Do NOT

- **Widen a pool to find a match**: no reaching past `rotationDepth`, past the return
  threshold or past a foul-trouble hold (#052 D; the coach's chart decides).
- **Add a rule about what the five must hold** (#052 A).
- **Draw RNG, move a draw, or make one conditional** (#051 H).
- **Let the group rule keep a disqualified player on** when anyone is eligible (#052 E).
- **Change when players leave or return**, or check subs less often: that is
  `gametime-adz`, measured on its own after this lands.
- **Re-tune anything toward slot 1 or 3P%**: both are accepted gaps (#051 K, `gametime-asb`).

### Open at execution — how each resolved

- The groups: a `PositionGroup` enum; each `PlayerGameState` holds its set. A null position
  is in every group.
- The "fresher than the tired player" check: kept.
- The tallies: a `SubstitutionMix` record in `GameData`, handed out through `SimResult`;
  `RotationState.Swap` carries the fallback flag.

### Verified facts (design pass, against code and data)

- `freshestEligibleBench(pool)` (`RotationState` ~445) is the only selector, called from
  `replaceFouledOut` (full `bench()`), `runFoulTroubleSub` (`softBench()`) and
  `runFatigueSubs` (`softBench()` filtered to energy ≥ the return threshold). Ties break by
  squad index, so rested starters come first.
- `bench()` is squad order: starters (unordered among themselves) then the bench by
  `rotationOrder`. `benchWithinDepth()` takes its first `rotationDepth` entries, so a
  benched starter takes a window slot. `sim.base-rotation-depth` is 4.
- `PlayerGameState` reads `Player.position` once today, for `isCenter()` (the jump ball).
  The generated enum is `PG CG SG W SF F PF FC C`; seed data spells the wing `WING`, mapped
  to `W` by the entity enum.
- Seed rosters: of 40 teams, only VAN has no guard-group player in its first four bench
  slots (FC FC F F); every team has a big there.
- `TestPlayerFactory.createRotationPlayer` sets no position; `createJumper` does.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Group substitutions** (check every 8 possessions, no fatigue-sub cap) →
  `gametime-adz`, after this phase; **late-game offense/defense swaps** → `gametime-zii`,
  blocked by this phase; **top-minutes slot** → `gametime-asb`; **plus/minus** →
  `gametime-qs7`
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
