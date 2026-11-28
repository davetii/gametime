# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.23 — the jump ball, EXECUTED (2026-11).** The first sub-phase of the
Phase 3 revisit, designed as [decisions.md](decisions.md) **#049**; built in `gametime-9er`.
Next session: the next revisit design pass, which rewrites this file.

Phase 3 is an **open arc**. `gametime-3sc` (check-in/check-out events) is the next candidate;
its own design pass still has open questions, so it follows this one.

---

## Design pass — how each question resolved

The reasoning behind #049's letters. Deleted when §3.23 closes; the letters are the record.

| Q | Question | Resolved as | Why, in one line |
|---|---|---|---|
| 1 | Who starts Q2–Q4 | #049 B | User call: college style over the NBA rule (loser Q2 and Q3, winner Q4) |
| 2 | Overtime | #049 A | User call: each OT opens with its own jump ball, not the arrow |
| 3 | Who jumps | #049 C | User call: the center. 7 of 40 seeded teams start no C (ATL, JACK, KC, MIA, NY, TENN, TOR; every one starts an FC), and in OT the starting center may be benched or out, so the rule reads the floor, not the lineup |
| 4 | What decides the tip | #049 D | User call: five attributes over a new `jumpBall` skill. #032 C's objection (a second route to a signal a skill already carries) does not apply: no skill covers jumping |
| 5 | Play type and outcome | #049 A | A new play type is the expensive kind (closed enum); a tip is not a shot, rebound or turnover, so it earns one. Self-describing outcomes, like the free-throw sources |
| 6 | RNG | #049 E | The bead proposed a separate stream to keep seeded tests stable. It cannot: when away wins, every possession after the tip draws different numbers. Draw position is fixed so a seed still replays exactly |
| 7 | The tip-off's time vs `game.played_at` | #049 A | Not this phase's question: the event stores no time, as no event does. Parked as `gametime-vpe` |
| 8 | Order with `gametime-3sc`'s check-ins | #049 F | Check-ins first. The two do not depend on each other; whichever lands second orders its events around the other's |
| 9 | Calibration | #049 G | Possession totals per period are unchanged; the engine has no clock, so the last possession of a period is not special |
| 10 | Mid-game jump balls (held balls) | #049 H | Out of scope → `gametime-dcr`. Under college rules a held ball goes to the arrow, so it may not be a `JUMP_BALL` at all |

---

## §3.23 execution plan (decisions.md #049 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Step 3
touches `PossessionEngine`, so run the sim tests **alone** afterwards (CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: every seeded game changes.** The tip adds a draw and, when the
away team wins, reorders every possession (#049 E). Seeded tests that pin exact numbers
re-baseline; that is expected, not a finding. **Possession totals must not move**: per team,
per period and per game, `home == away` (#045 F) still holds. Run the harness on seeds
1000–5000 before Step 1 and after Step 3; every 5-seed mean should sit within noise of the
baseline (#049 G). The harness (profile from the ENVIRONMENT, confirm `Profiles:
local,baseline` and all four reconciliation lines `OK`):

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false; done
```

**Step 0 — baseline and claim**
- [x] `bd update gametime-9er --claim --sandbox`.
- [x] Run the harness on the five seeds **before any change**; keep the output.

**Step 1 — the play type (#049 A)**
- [x] `PlayType.JUMP_BALL` in `entity/PlayType.java`.
- [x] The OpenAPI enum in `gametime-api/yml/gametime.yaml` (`[SHOT, TURNOVER, REBOUND, FOUL,
      FREE_THROW]`, ~line 830). ⚠ `EntityMapper` maps through `GameEvent.PlayTypeEnum.fromValue`,
      which **throws** on a value the spec lacks: the spec change is not optional.
- [x] No schema change: `game_event.play_type` is `VARCHAR(15)` with no check constraint.
- [x] Outcome constants `OPENING_TIP` / `OVERTIME_TIP` beside the engine's other outcome
      constants.
- [x] `BoxScoreSummarizer`'s switch: an explicit no-op `case JUMP_BALL -> {}`. A tip credits
      no box-score column.

**Step 2 — the jumper and the roll (#049 C, D)**
- [x] `PlayerGameState` gains the jumper's inputs at construction: the player's `position`
      and the sum `size + agility + verticality + wingspan + strength`, each attribute
      null-safe through `attrToDouble` (league average 10), like `endurance` and `energy`.
- [x] Jumper selection over a team's `onFloor()`: a `C`, else the largest `size`; ties
      (two Cs, or equal size) → the larger `size`, then squad order.
      *Built:* `RotationState.jumper()`; `PlayerGameState` keeps `isCenter`, `size` and the
      summed `jumpWeight`; the roll is `PossessionEngine.jumpBall`.
- [x] The roll: one `rng.nextDouble()`; the home jumper wins if it is below
      `wHome / (wHome + wAway)`.
- [x] Unit tests: a C beats a bigger non-C to the jump; no C → the largest size; two Cs →
      the larger size; the probability at equal and unequal weights; null attributes.

**Step 3 — the engine (#049 A, B, E, F)**
- [x] `PossessionEngine.simulate()`: the first offense of each period is no longer
      `poss % 2 == 0` → home. Period 1 and every OT period: the tip winner's team. Periods
      2–4: the opening-tip loser, winner, loser. Within a period, possessions still alternate.
- [x] ⚠ **Draw position (#049 E):** on the period's first iteration, run both teams'
      `advancePossession` **first** (unchanged order: home, away), then pick the jumpers and
      roll, then build the `Possession` with the winner on offense. The jumpers are then on
      the floor for the possession they decide. `offense`/`defense` are currently chosen
      before `advancePossession`; move that after the tip.
- [x] Emit `JUMP_BALL` as the possession's **first** event (`p.emit`, which gives it the
      winner's team as offense and the period), **before** `awardTechnicalFoul` (#049 F).
- [x] Tests: exactly one `JUMP_BALL` per game plus one per OT period, each the first event
      of its period; outcome by period; primary and opponent on opposite teams and both on
      the floor; the first offense of Q2–Q4 follows the arrow; `home == away` possessions
      still holds.
- [x] Re-baseline the seeded expectations that move; check each one moved because of the
      tip, not something else. Run the sim tests alone, then the harness (#049 G).
      *Built:* nothing re-baselined: no seeded test pinned an exact result. The only failure
      was the counterparty allow-list in `GameSimulatorIntegrationTest`, which gained
      `JUMP_BALL/`. Harness: 10 seeds before and after (#049 G).

**Step 4 — docs and beads**
- [x] [game-events.md](game-events.md): the master table gains `JUMP_BALL` /
      `OPENING_TIP` and `OVERTIME_TIP`; rule 3's enum list gains `JUMP_BALL`.
- [x] [game.md](game.md) *Game structure*: replace "Possessions strictly alternate, **home
      first**" with the tip and the arrow. *Simplifications and gaps*: no held balls.
      Reference-doc rules: no `#NNN`, no history.
- [x] [player.md](player.md): the five attributes the engine now reads directly, and for what.
- [x] Confirm [possession-flow.puml](possession-flow.puml)'s period-start box matches what
      shipped; render and look at the PNG.
- [x] [roadmap.md](roadmap.md): flip §3.23 to `[x]` with a few-line landing note citing #049.
- [x] Edit any #049 letter the build diverged from. Close `gametime-9er` after
      `grep -rn gametime-9er docs/ CLAUDE.md`.

### Do NOT

- **Add a skill** for jumping, or route the tip through an existing one (#049 D).
- **Use a second RNG stream**, or make the tip's draw conditional (#049 E).
- **Jump at the start of Q2–Q4** (#049 B), or on held balls (#049 H).
- **Store a time on the event**, or read `create_date` (#049 A, #045 G).
- **Add check-in/check-out events**: that is `gametime-3sc`.

### Open at execution (builder's call, no design decision needed)

- Where jumper selection lives: `RotationState` (it owns the floor) or a small resolver.
- Whether `PlayerGameState` stores the five attributes or only their sum.

### Verified facts (design pass, against code)

- `PossessionEngine.simulate()` sets `homeOnOffense = (poss % 2 == 0)` with `poss` restarting
  each period, and chooses `offense`/`defense` **before** both `advancePossession` calls;
  `Possession.of` takes the sequence, and `awardTechnicalFoul` emits through the possession.
- `PlayerGameState` reads only skills, plus `endurance`/`energy` through `attrToDouble`; the
  `Player` model carries `size`, `agility`, `verticality`, `wingspan`, `strength` and
  `position` (`PG CG SG WING SF F PF FC C`).
- `BoxScoreSummarizer.summarize` switches on `playType` with no default.
- The seeded rosters: 40 teams; 7 start no `C`; none starts two.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Check-in/check-out events** → `gametime-3sc`; plus/minus, blocked by it → `gametime-qs7`;
  substitution selection, blocked by it → `gametime-a0f`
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
  (it carries all 63 tunables), and **order is positional**: putting it last lets it win and
  silently neutralizes an era profile. The report's effective-config dump catches that.
- **Do not touch `MAX_OFFENSIVE_RETENTIONS_PER_POSSESSION`'s baseline value** without its
  own recalibration pass (#034 B).
