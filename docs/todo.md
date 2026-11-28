# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.24 — check-in/check-out events, BUILT (2026-11), awaiting commit.** The
second sub-phase of the Phase 3 revisit, designed as [decisions.md](decisions.md) **#050**;
built in `gametime-3sc`. Next session: the next design pass, which rewrites this file.

Phase 3 is an **open arc**. `gametime-a0f` (substitution selection) is blocked by this phase
and is the next candidate; it changes outcomes, so it lands only after this one is proven
neutral.

---

## Design pass — how each question resolved

The reasoning behind #050's letters. Deleted when §3.24 closes; the letters are the record.

| Q | Question | Resolved as | Why, in one line |
|---|---|---|---|
| 1 | One play type or two | #050 A | Two keep `outcome` free to say why; one costs the same enum change |
| 2 | Does the outcome say why | #050 B | Free strings (game-events.md rule 3), and `gametime-a0f` needs subs counted by cause to verify against |
| 3 | Which team is the player on | #050 D | User call. `offense`/`defense` belong to the possession and nothing else names a team. Reusing `committing_team_id` costs no schema; a new column (1.0.4 append + spec) or keeping `team_id` from the squad were the alternatives |
| 4 | Period and sides of the starter events | #050 C | Period 0 was already rejected (`gametime-ta7` Q3). The tip is rolled before the first possession is built, so its sides are known; technicals already ride the possession after them |
| 5 | Where sub events land | #050 E | `RotationState` swaps before the `Possession` exists, so it cannot emit; it hands its swaps back as it already hands back the technical |
| 6 | What the box score derives | #050 G | User call: the guard covers the new columns, so a missed check-in fails the game loudly instead of saving a wrong line. Minutes stay out: no possession marker in the log |
| 7 | Diagrams | Step 5 | Not a resolver and not a retention path: the rotation file gains the emit, the overview's game start gains the starters |

---

## §3.24 execution plan (decisions.md #050 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 2–3
touch `RotationState` and `PossessionEngine`, so run the sim tests **alone** afterwards
(CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: no game outcome changes (#050 H).** No RNG is drawn and nothing
reads the new events. What does move: total event counts, and every test that finds an event
**by its index** (see *Verified facts*). Re-point those; that is expected, not a finding. A
test failing on a **seeded number** is a finding: the neutrality claim is false, stop and look.

The proof is a same-seed harness diff (profile from the ENVIRONMENT; confirm `Profiles:
local,baseline` and all four reconciliation lines `OK`):

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false; done
```

**Step 0 — baseline**
- [x] Run the harness on the five seeds **before any change**; keep the output.

**Step 1 — the play types (#050 A, B)**
- [x] `PlayType.CHECK_IN`, `PlayType.CHECK_OUT` in `entity/PlayType.java`.
- [x] The OpenAPI enum in `gametime-api/yml/gametime.yaml` (~line 830). The spec's
      `committingTeamId` description (~line 854) gains the check-in/check-out meaning (#050 D).
- [x] No schema change: `game_event.play_type` is `VARCHAR(15)`, and `CHECK_OUT` is 9.
- [x] Outcome constants beside the engine's others: `STARTER`, `SUBSTITUTE`, `FATIGUE`,
      `FOUL_TROUBLE`, `FOULED_OUT`, `EJECTED`. None collides with an existing outcome.
- [x] `BoxScoreSummarizer`'s switch: explicit cases for both (no default exists). They
      credit no stat column; Step 4 reads them.

**Step 2 — the rotation hands back its swaps (#050 B, E)**
- [x] `RotationState` records each swap it makes as (out, in, cause), in the order made, and
      the engine takes them after each `advancePossession`. Causes by tier:
      `replaceFouledOut` → `FOULED_OUT` when fouls reach the limit, else `EJECTED`;
      `runFoulTroubleSub` → `FOUL_TROUBLE`; `runFatigueSubs` → `FATIGUE`.
- [x] No swap, no record: the never-below-5 case and a yielded foul-trouble sit emit nothing
      (#050 F).
- [x] ⚠ No RNG change: the three draws stay where they are.
- [x] Unit tests per tier: the cause, the order of several forced swaps in one call, and an
      empty list when nothing changes.

**Step 3 — the engine emits (#050 C, D, E)**
- [x] The opening five of each team, read **before** the first `advancePossession`, become
      ten `CHECK_IN`/`STARTER` events: the first events of the first possession, home five
      then away five, in squad order.
- [x] At the top of every possession: home's swaps then away's, each a `CHECK_OUT` then a
      `CHECK_IN`; then `JUMP_BALL`; then technicals (#049 F extended).
- [x] Each event: primary = the player, `committing_team_id` = his team, assist and
      opponent null; period and sides are the possession's.
- [x] Tests (invariants, not seeds): replaying the log gives exactly five on the floor per
      team at every event; every `CHECK_OUT` is followed by its team's `CHECK_IN`; nobody
      checks in while on the floor or out while off it; exactly five `STARTER`s per team;
      a scorer is always on the floor by the log; same seed, same log.

**Step 4 — the box score reads the log (#050 G)**
- [x] The summary derives, per player: started (a `STARTER` check-in), took the floor (any
      `CHECK_IN`) and team (`committing_team_id` of his check-ins).
- [x] `GameSimulator` writes `box_score.started`, `team_id` and the row predicate from the
      summary instead of `PlayerGameState`.
- [x] `verifyAgainstCounters` compares all three with `startedGame()`, `tookFloor()` and
      `getTeamId()`; a mismatch throws. Test each mismatch.
- [x] Minutes unchanged (#023 A).

**Step 5 — re-point tests, verify, docs**
- [x] Re-point the index-based tests (*Verified facts*). Rewrite
      `nonFoulEventsCarryNoCommittingTeam`: FOUL, `CHECK_IN` and `CHECK_OUT` carry it, the
      rest stay null.
- [x] Harness on the five seeds after; diff against Step 0: **identical line for line**.
      Add one count line, check-outs by cause per team-game: it gives `gametime-a0f` its
      baseline and measures the event volume (risks.md *Simulation performance*).
- [x] [game-events.md](game-events.md): master-table rows for both types; rule 3's enum
      list; the `committing` column now names the team on check-ins too.
- [x] [game.md](game.md): the `committing_team_id` row (~line 54, "every FOUL event and only
      those"); where `box_score.started` and `team_id` come from. No `#NNN`, no history.
- [x] [possession-flow-rotation.puml](possession-flow-rotation.puml): each tier records its
      swap and cause; the note "The step emits no events" becomes "returns the technical's
      committer and its swaps; PossessionEngine emits them".
      [possession-flow.puml](possession-flow.puml): the game start gains the ten `STARTER`
      check-ins before the period-start box. Render both and look at the PNGs.
- [x] [roadmap.md](roadmap.md): flip §3.24 to `[x]` with a few-line landing note citing #050.
- [x] Edit any #050 letter the build diverged from. Close `gametime-3sc` after
      `grep -rn gametime-3sc docs/ CLAUDE.md`; `gametime-a0f` and `gametime-qs7` unblock.

### Do NOT

- **Draw RNG, or move a draw**, anywhere in this phase (#050 H).
- **Emit check-outs at period or game end** (#050 F), or use period 0 (#050 C).
- **Put a teammate in `opponent_player_id`**, or pair the out and in in one event (#050 E).
- **Read `committing_team_id` without a `play_type` filter** anywhere new (#050 D).
- **Derive minutes from the log**, or change who gets subbed: that is `gametime-a0f`.
- **Build plus/minus**: that is `gametime-qs7`.

### Open at execution (builder's call, no design decision needed)

- How swaps reach the engine: a returned list, or a drain method on `RotationState`.
- Whether the summary's new facts live on `BoxScoreSummarizer.Line` or beside it.

### Verified facts (design pass, against code)

- `advancePossession` drains and recovers, takes its three draws, then runs
  `replaceFouledOut` (any number of swaps), `runFoulTroubleSub` (at most one),
  `runFatigueSubs` (at most one). Every swap already calls `markTookFloor()`.
- `PossessionEngine.simulate()` runs both teams' `advancePossession` before building each
  `Possession`; the tip is rolled before `Possession.of`, and `JUMP_BALL` is the
  possession's first emit, before `awardTechnicalFoul`.
- `GameData.periodFoulCount` filters on `PlayType.FOUL` before reading `committingTeamId`;
  it is the column's only production reader.
- `startedGame` is marked in the `RotationState` constructor (#045 E); `GameSimulator`
  writes `started`, `team_id` and the row predicate from `PlayerGameState`.
- Tests that will move: `PossessionEngineTest` `subList(3, …)` (~1574) and
  `subList(bonusFoulsPerPeriod…)` (~1601, ~1632); the tip test asserting "a tip is its
  period's first event" (~3369), now false in Q1 and possibly in OT;
  `GameSimulatorIntegrationTest.nonFoulEventsCarryNoCommittingTeam` (~405).
- `gametime-frontend` reads no `playType`.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Substitution selection**, blocked by this phase → `gametime-a0f`; **plus/minus**,
  blocked by it → `gametime-qs7`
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
  over-dispersion **#031**, the foul handoff **#047**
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
